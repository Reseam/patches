// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.reviews

import app.reseam.bundle.objects
import app.reseam.bundle.openHttp
import app.reseam.bundle.send
import java.io.IOException
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import java.net.URLEncoder
import org.json.JSONObject
import org.json.JSONTokener

private const val API = "https://manti.vendicated.dev/api/reviewdb"
private const val TIMEOUT_MS = 10_000
private const val SYSTEM_REVIEW = 3

// ReviewDB answers sign-in without a client mod on its list with a token it never stored. Its maintainer asked
// Reseam to send Vendetta's.
private const val CLIENT_MOD = "vendetta"

class Reviewer(val discordId: String, val username: String)

class Review(val id: Long, val comment: String, val timestamp: Long, val sender: Reviewer, val isNotice: Boolean)

class ReviewPage(val reviews: List<Review>, val hasNextPage: Boolean, val reviewCount: Int)

/** ReviewDB's HTTP API, the service other Discord clients keep their user reviews in. */
object ReviewDb {
    const val CLIENT_ID = "915703782174752809"
    const val SCOPE = "identify"
    const val REDIRECT_URI = "$API/auth"

    fun reviews(user: String, offset: Int): ReviewPage {
        val page = request("GET", "/users/$user/reviews" + if (offset > 0) "?offset=$offset" else "")
        return ReviewPage(
            page.getJSONArray("reviews").objects().map(::review),
            page.optBoolean("hasNextPage"),
            page.optInt("reviewCount"),
        )
    }

    fun add(user: String, comment: String, token: String) {
        request("PUT", "/users/$user/reviews", JSONObject().put("userid", user).put("comment", comment), token)
    }

    // ReviewDB's own clients put the review id in the user's place.
    fun delete(review: Long, token: String) {
        request("DELETE", "/users/$review/reviews", JSONObject().put("reviewid", review), token)
    }

    fun report(review: Long, token: String) {
        request("PUT", "/reports", JSONObject().put("reviewid", review), token)
    }

    /** Whether ReviewDB still accepts [token]. */
    fun accepts(token: String): Boolean =
        try {
            request("POST", "/users", token = token)
            true
        } catch (error: ReviewDbException) {
            if (error.status != HTTP_UNAUTHORIZED) throw error
            false
        }

    /** The token ReviewDB gives for the code in Discord's redirect [location] after authorizing it. */
    fun signIn(location: String): String {
        require(location.startsWith(REDIRECT_URI)) { "Discord redirected to $location" }
        return fetch("GET", "$location&clientMod=${URLEncoder.encode(CLIENT_MOD, "UTF-8")}", null, null).getString("token")
    }

    private fun request(method: String, path: String, body: JSONObject? = null, token: String? = null) = fetch(method, API + path, body, token)

    private fun fetch(method: String, url: String, body: JSONObject?, token: String?): JSONObject =
        openHttp(url) {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            token?.let { setRequestProperty("Authorization", it) }
            body?.let {
                setRequestProperty("Content-Type", "application/json")
                send(it.toString().toByteArray())
            }
            val ok = responseCode in 200..299
            val text = (if (ok) inputStream else errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = text.takeIf(String::isNotBlank)?.let { JSONTokener(it).nextValue() as? JSONObject } ?: JSONObject()
            if (!ok) throw ReviewDbException(responseCode, json.optString("message"))
            json
        }

    private fun review(json: JSONObject): Review {
        val sender = json.getJSONObject("sender")
        return Review(
            json.getLong("id"),
            json.getString("comment"),
            json.getLong("timestamp"),
            Reviewer(sender.getString("discordID"), sender.getString("username")),
            json.optInt("type") == SYSTEM_REVIEW,
        )
    }
}

/** A refused ReviewDB request, with ReviewDB's own explanation when it gives one. */
class ReviewDbException(val status: Int, val reason: String) : IOException(reason.ifEmpty { "ReviewDB HTTP $status" })

