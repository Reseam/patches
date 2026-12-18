// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.accountlocation

import android.content.Context
import android.content.SharedPreferences
import app.reseam.bundle.Logger
import app.reseam.bundle.jsonObject
import app.reseam.bundle.postToMainThread
import app.reseam.x.api.ApiException
import app.reseam.x.api.fetch
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import org.json.JSONObject

private const val STORE = "reseam_x_account_locations"
private const val MAX_STORED = 5_000
// As long as the community cache keeps a record.
private const val KEPT_MS = 60L * 24 * 60 * 60 * 1_000
private const val RETRY_MS = 60_000L

/**
 * Account locations. X answers one account at a time and limits how often it may be asked, so they come from
 * the community cache, and X is asked only for an account the user taps. Answers are kept on the phone.
 */
internal object AccountLocations {
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "Reseam-Locations").apply { isDaemon = true } }
    private lateinit var store: SharedPreferences
    private val notCached: MutableSet<Account> = ConcurrentHashMap.newKeySet()
    @Volatile private var pausedUntil = 0L

    fun init(context: Context) {
        store = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
    }

    /**
     * Hands [onKnown] the location of [account] on the main thread while it is still [wanted]: null when X says it
     * has none. [onUnknown] runs instead when neither the phone nor the cache knows.
     */
    fun find(account: Account, wanted: () -> Boolean, onKnown: (AccountLocation?) -> Unit, onUnknown: () -> Unit) {
        worker.execute {
            val stored = stored(account.id)
            when {
                stored != null -> deliver(wanted) { onKnown(stored.location()) }
                account in notCached -> deliver(wanted, onUnknown)
                wanted() -> CommunityCache.lookup(account) { cached ->
                    if (cached == null) {
                        notCached += account
                        deliver(wanted, onUnknown)
                    } else {
                        keep(account.id, cached.location, cached.seenAt)
                        deliver(wanted) { onKnown(cached.location) }
                    }
                }
            }
        }
    }

    /** Asks X where [account] is based, for the user's tap, and shares the answer with the community cache. */
    fun ask(account: Account, wanted: () -> Boolean, onKnown: (AccountLocation?) -> Unit, onFailed: () -> Unit) {
        worker.execute {
            val about = if (System.currentTimeMillis() < pausedUntil) null else aboutProfile(account.id)
            if (about == null) return@execute deliver(wanted, onFailed)
            val place = about.optString("account_based_in")
            val location = AccountLocation(place, about.optBoolean("location_accurate", true)).takeIf { place.isNotEmpty() }
            keep(account.id, location, System.currentTimeMillis())
            location?.let { CommunityCache.contribute(account, it, about.optString("source")) }
            deliver(wanted) { onKnown(location) }
        }
    }

    private fun deliver(wanted: () -> Boolean, action: () -> Unit) {
        postToMainThread { if (wanted()) action() }
    }

    private fun aboutProfile(accountId: String): JSONObject? {
        val answer =
            try {
                fetch("/graphql/${aboutProfileQueryId()}/AboutProfileQuery", "variables" to jsonObject("rest_id" to accountId).toString())
            } catch (e: IOException) {
                pausedUntil = (e as? ApiException)?.retryAtMillis ?: (System.currentTimeMillis() + RETRY_MS)
                Logger.warn(e) { "X gave no account location" }
                return null
            }
        return answer.optJSONObject("data")?.optJSONObject("user_result_by_rest_id")?.optJSONObject("result")?.optJSONObject("about_profile")
            ?: JSONObject()
    }

    private fun stored(accountId: String): JSONObject? =
        store.getString(accountId, null)?.let(::JSONObject)?.takeIf { System.currentTimeMillis() - it.getLong("at") < KEPT_MS }

    private fun JSONObject.location(): AccountLocation? = optJSONObject("location")?.let(AccountLocation::fromJson)

    private fun keep(accountId: String, location: AccountLocation?, at: Long) {
        val edit = store.edit()
        if (store.all.size >= MAX_STORED) edit.clear()
        edit.putString(accountId, jsonObject("at" to at, "location" to location?.toJson()).toString()).apply()
    }
}
