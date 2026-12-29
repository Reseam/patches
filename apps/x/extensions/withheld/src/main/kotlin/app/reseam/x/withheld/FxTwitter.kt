// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.withheld

import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import java.io.IOException
import java.net.HttpURLConnection
import org.json.JSONObject

private class Refusal(code: Int) : IOException("FxTwitter answered HTTP $code")

// Protected accounts are refused even when a response carries them.
internal object FxTwitter {
    private const val API = "https://api.fxtwitter.com/2"
    private const val TIMEOUT_MS = 15_000
    private const val RETRIES = 2

    fun status(id: String): FxStatus? =
        get("status/$id")?.optJSONObject("status")?.toFxStatus()?.takeIf { it.id == id && !it.author.isProtected }

    fun profile(userId: String): FxAuthor? =
        get("profile/id:$userId")?.optJSONObject("user")?.toFxAuthor()?.takeIf { it.id == userId && !it.isProtected }

    /** A page of a profile's posts, or null for an account that is gone or protected. */
    fun posts(userId: String, cursor: String?, onlyMedia: Boolean): FxPage? {
        repeat(RETRIES) {
            try {
                return page(userId, cursor, onlyMedia)
            } catch (refusal: Refusal) {
                // It answers HTTP 500 now and then, and always for an account that is gone.
                profile(userId) ?: return null
                Logger.warn(refusal) { "FxTwitter failed, trying again" }
            }
        }
        return page(userId, cursor, onlyMedia)
    }

    private fun page(userId: String, cursor: String?, onlyMedia: Boolean): FxPage? {
        val query = arrayOf("count" to "20", "cursor" to cursor)
        // Without its replies, FxTwitter often answers HTTP 500 for a profile.
        val answer =
            if (onlyMedia) get("profile/id:$userId/media", *query) else get("profile/id:$userId/statuses", *query, "with_replies" to "1")
        return answer?.toFxPage()?.let { page -> page.copy(statuses = page.statuses.filterNot { it.author.isProtected }) }
    }

    private fun get(path: String, vararg query: Pair<String, String?>): JSONObject? {
        val builder = Uri.parse("$API/$path").buildUpon()
        query.forEach { (key, value) -> value?.let { builder.appendQueryParameter(key, it) } }
        return openHttp(builder.build().toString()) {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "Reseam/X")
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) return@openHttp null
            if (responseCode != HttpURLConnection.HTTP_OK) throw Refusal(responseCode)
            JSONObject(inputStream.bufferedReader().use { it.readText() })
        }
    }
}
