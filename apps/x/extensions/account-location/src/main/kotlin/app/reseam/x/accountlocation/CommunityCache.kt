// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.accountlocation

import app.reseam.bundle.Logger
import app.reseam.bundle.jsonObject
import app.reseam.bundle.openHttp
import app.reseam.bundle.send
import java.net.HttpURLConnection
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONObject

private const val API = "https://x-posed-cache.xaitax.workers.dev"
private const val TIMEOUT_MS = 8_000
private const val BATCH = 100
private const val GATHER_MS = 200L
// X-Posed's own client sends at most 30 requests a minute.
private const val REQUEST_INTERVAL_MS = 2_000L
private const val PAUSE_MS = 60_000L

internal class CachedLocation(val location: AccountLocation, val seenAt: Long)

/**
 * X-Posed's community cache: the account locations its users got from X, shared under their handles.
 * See https://github.com/xaitax/x-account-location-device.
 */
internal object CommunityCache {
    private val scheduler = Executors.newSingleThreadScheduledExecutor { Thread(it, "Reseam-LocationCache").apply { isDaemon = true } }
    private val waiting = LinkedHashMap<Account, (CachedLocation?) -> Unit>()
    private var flushScheduled = false
    private var lastRequest = 0L
    private var pausedUntil = 0L

    /** Hands [onAnswer] the record of [account], or null when the cache has none, on the cache's thread. */
    @Synchronized
    fun lookup(account: Account, onAnswer: (CachedLocation?) -> Unit) {
        waiting[account] = onAnswer
        scheduleFlush()
    }

    fun contribute(account: Account, location: AccountLocation, source: String) {
        val record = jsonObject("l" to location.place, "d" to source, "a" to location.isAccurate, "id" to account.id)
        scheduler.execute {
            runCatching { request("/contribute", jsonObject("entries" to jsonObject(account.key to record))) }
                .onFailure { Logger.warn(it) { "The location cache took no contribution" } }
        }
    }

    // Called holding the lock.
    private fun scheduleFlush() {
        if (flushScheduled) return
        flushScheduled = true
        val now = System.currentTimeMillis()
        scheduler.schedule(::flush, maxOf(GATHER_MS, lastRequest + REQUEST_INTERVAL_MS - now, pausedUntil - now), TimeUnit.MILLISECONDS)
    }

    private fun flush() {
        val batch =
            synchronized(this) {
                lastRequest = System.currentTimeMillis()
                waiting.entries.take(BATCH).associate { it.toPair() }.also { waiting.keys.removeAll(it.keys) }
            }
        try {
            val records = request("/lookup?users=${batch.keys.joinToString(",") { it.key }}", null).optJSONObject("results") ?: JSONObject()
            batch.forEach { (account, onAnswer) -> onAnswer(records.optJSONObject(account.key)?.toCachedLocation(account)) }
        } catch (e: Exception) {
            synchronized(this) { pausedUntil = System.currentTimeMillis() + PAUSE_MS }
            Logger.warn(e) { "The location cache is unavailable" }
        }
        synchronized(this) {
            flushScheduled = false
            if (waiting.isNotEmpty()) scheduleFlush()
        }
    }

    // Anyone can add to the cache, so a record must name the same account and a place.
    private fun JSONObject.toCachedLocation(account: Account): CachedLocation? {
        if (has("id") && optString("id") != account.id) return null
        val place = optString("l").take(100).trim().ifEmpty { return null }
        return CachedLocation(AccountLocation(place, optBoolean("a", true)), optLong("t") * 1_000)
    }

    private fun request(path: String, body: JSONObject?): JSONObject =
        openHttp("$API$path") {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "Reseam/X")
            if (body != null) {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                send(body.toString().toByteArray())
            }
            if (responseCode != HttpURLConnection.HTTP_OK) error("$path answered HTTP $responseCode")
            JSONObject(inputStream.bufferedReader().use { it.readText() })
        }
}
