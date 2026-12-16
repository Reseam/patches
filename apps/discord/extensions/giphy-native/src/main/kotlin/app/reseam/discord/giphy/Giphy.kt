// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.giphy

import android.net.Uri
import app.reseam.bundle.jsonObject
import app.reseam.bundle.objects
import app.reseam.bundle.openHttp
import java.io.IOException
import java.net.HttpURLConnection.HTTP_OK
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

private const val API = "https://api.giphy.com/v1/gifs"

// The key giphy.com's own pages call the API with.
private const val KEY = "Gc7131jiJuvI7IdN0HZ1D7nh0ow5BU6g"
private const val FIELDS = "id,title,url,images.fixed_width,images.original.webp"
private const val RATING = "pg-13"
private const val TIMEOUT_MS = 10_000

// Giphy answers a request for more with none.
private const val MAX_GIFS = 100

private val network = Executors.newCachedThreadPool { Thread(it, "Reseam-Giphy").apply { isDaemon = true } }

/** Giphy's GIFs, as Discord's API describes the ones it finds. */
object Giphy {
    fun search(query: String, limit: Int, locale: String) = request("search", limit, locale) { appendQueryParameter("q", query) }

    fun trending(limit: Int, locale: String) = request("trending", limit, locale)

    private fun request(list: String, limit: Int, locale: String, parameters: Uri.Builder.() -> Unit = {}): CompletableFuture<JSONArray> {
        val url = Uri.parse(API).buildUpon()
            .appendPath(list)
            .appendQueryParameter("api_key", KEY)
            .appendQueryParameter("fields", FIELDS)
            .appendQueryParameter("rating", RATING)
            .appendQueryParameter("limit", limit.coerceAtMost(MAX_GIFS).toString())
            .appendQueryParameter("lang", locale)
            .apply(parameters)
            .toString()
        return CompletableFuture.supplyAsync({ JSONArray(fetch(url).getJSONArray("data").objects().map(::gif)) }, network)
    }

    private fun fetch(url: String) = openHttp(url) {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        if (responseCode != HTTP_OK) throw IOException("Giphy HTTP $responseCode")
        JSONObject(inputStream.bufferedReader().use { it.readText() })
    }

    private fun gif(json: JSONObject): JSONObject {
        val images = json.getJSONObject("images")
        val shown = images.getJSONObject("fixed_width")
        return jsonObject(
            "id" to json.getString("id"),
            "title" to json.getString("title"),
            "url" to json.getString("url"),
            "src" to shown.getString("webp"),
            "gif_src" to images.getJSONObject("original").getString("webp"),
            "preview" to shown.getString("webp"),
            "width" to shown.getInt("width"),
            "height" to shown.getInt("height"),
        )
    }
}
