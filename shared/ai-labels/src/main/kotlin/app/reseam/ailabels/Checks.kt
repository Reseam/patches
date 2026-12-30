// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.ailabels

import android.util.LruCache
import app.reseam.ailabels.settings.AiLabelsStrings
import app.reseam.bundle.Logger
import app.reseam.crowdcache.Crowdcache
import app.reseam.crowdcache.CrowdcacheLookups
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONObject

sealed interface CheckState<out V : Verdict> {
    data object Checking : CheckState<Nothing>

    /** Crowdcache is asked for a verdict that the detector gives only on request. */
    data object LookingUp : CheckState<Nothing>

    /** Nobody shared a verdict, and the user did not ask for one. */
    data object Unasked : CheckState<Nothing>

    data class Done<out V : Verdict>(val verdict: V) : CheckState<V>

    data object DailyLimit : CheckState<Nothing>

    data object NeedsConsent : CheckState<Nothing>

    data object Failed : CheckState<Nothing>
}

/**
 * One kind of check by one detector. An item's verdict comes from memory, then crowdcache under
 * [namespace], then, when the user's [login] can check and the item is [automatic] or the user asked, the detector;
 * the detector's result goes to crowdcache. The detector's daily limit resets at midnight in [limitZone].
 */
abstract class Checks<I, V : Verdict>(
    private val detector: String,
    private val namespace: String,
    private val login: Login,
    private val limitZone: ZoneId,
    parallel: Int,
) {
    private val verdicts = LruCache<String, V>(REMEMBERED)
    private val queued = ConcurrentHashMap.newKeySet<String>()
    private val failed = ConcurrentHashMap.newKeySet<String>()
    private val notCached = ConcurrentHashMap.newKeySet<String>()
    private val asked = ConcurrentHashMap.newKeySet<String>()
    private val lookups = CrowdcacheLookups(namespace)
    private val network = Executors.newScheduledThreadPool(parallel)

    @Volatile private var limitedOn: LocalDate? = null
    @Volatile private var needsConsent = false

    /** Whether items go to the detector without the user asking for each. */
    protected open val automatic: Boolean get() = true

    protected abstract fun key(item: I): String

    /** The keys of the verdicts that serve [item], best first. */
    protected open fun sharedKeys(item: I): List<String> = listOf(key(item))

    protected abstract fun check(item: I): JSONObject

    protected abstract fun verdict(result: JSONObject): V

    /** What crowdcache gets of [result]. */
    protected open fun forSharing(result: JSONObject): JSONObject = result

    /** What a check of [item] costs the user at the detector. */
    open fun credits(item: I): Int = 0

    /** A public link to [verdict] of [item]. Runs off the main thread. */
    abstract fun share(item: I, verdict: V): String

    /** The detector's page with [verdict] of [item] in full. Runs off the main thread. */
    abstract fun fullAnalysis(item: I, verdict: V): String

    /** Null for an item crowdcache does not have while the login cannot check, so it shows no label. */
    fun state(item: I): CheckState<V>? {
        val key = key(item)
        verdicts[key]?.let { return CheckState.Done(it) }
        if (key in failed) return CheckState.Failed
        if (key in notCached) {
            if (!login.canCheck) return null
            blocked()?.let { return it }
            if (!isWanted(key)) return CheckState.Unasked
        }
        request(key, item)
        return if (isWanted(key)) CheckState.Checking else CheckState.LookingUp
    }

    fun prefetch(item: I) {
        state(item)
    }

    protected fun consentGiven() {
        needsConsent = false
        CheckEvents.notifyChanged()
    }

    fun retry(item: I) {
        failed.remove(key(item))
        CheckEvents.notifyChanged()
    }

    /** Sends [item] to the detector, unless crowdcache has a verdict by now. */
    fun ask(item: I) {
        val key = key(item)
        asked.add(key)
        notCached.remove(key)
        retry(item)
    }

    private fun isWanted(key: String): Boolean = automatic || key in asked

    private fun blocked(): CheckState<Nothing>? = when {
        needsConsent -> CheckState.NeedsConsent
        limitedOn == LocalDate.now(limitZone) -> CheckState.DailyLimit
        else -> null
    }

    private fun request(key: String, item: I) {
        if (!queued.add(key)) return
        if (key in notCached) return network.execute { scan(key, item) }
        val sharedKeys = sharedKeys(item)
        lookups.lookup(sharedKeys) { entries ->
            val verdict = sharedKeys.firstNotNullOfOrNull { shared -> entries[shared]?.let { readCached(shared, it) } }
            if (verdict != null) return@lookup finish(key, verdict)
            notCached.add(key)
            if (login.canCheck && blocked() == null && isWanted(key)) network.execute { scan(key, item) } else finish(key, null)
        }
    }

    private fun readCached(key: String, cached: JSONObject): V? =
        runCatching { verdict(cached) }
            .onFailure { Logger.warn(it) { "Crowdcache $namespace entry $key is unreadable" } }
            .getOrNull()

    private fun scan(key: String, item: I) {
        try {
            val result = check(item)
            finish(key, verdict(result))
            runCatching { Crowdcache.submit(namespace, key, forSharing(result)) }
                .onFailure { Logger.warn(it) { "Crowdcache $namespace submit failed" } }
        } catch (e: DetectorException.TooFast) {
            network.schedule({ scan(key, item) }, TOO_FAST_RETRY_SECONDS, TimeUnit.SECONDS)
        } catch (e: DetectorException.DailyLimit) {
            val today = LocalDate.now(limitZone)
            if (limitedOn != today) toast(AiLabelsStrings.aiLabelDailyLimit(detector))
            limitedOn = today
            finish(key, null)
        } catch (e: DetectorException.OutOfCredits) {
            if (key in asked) toast(AiLabelsStrings.aiLabelOutOfCredits(detector))
            failed.add(key)
            finish(key, null)
        } catch (e: DetectorException.NeedsConsent) {
            needsConsent = true
            finish(key, null)
        } catch (e: DetectorException.SignedOut) {
            if (login.isSignedIn) toast(AiLabelsStrings.aiLabelSessionExpired(detector))
            login.signOut()
            finish(key, null)
        } catch (e: Exception) {
            Logger.warn(e) { "$detector $namespace check of $key failed" }
            failed.add(key)
            finish(key, null)
        }
    }

    private fun finish(key: String, verdict: V?) {
        verdict?.let { verdicts.put(key, it) }
        queued.remove(key)
        CheckEvents.notifyChanged()
    }

    private companion object {
        const val REMEMBERED = 1_000
        const val TOO_FAST_RETRY_SECONDS = 30L
    }
}
