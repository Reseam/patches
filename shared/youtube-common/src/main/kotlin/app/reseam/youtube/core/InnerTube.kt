// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import app.reseam.bundle.Logger
import app.reseam.bundle.descendants
import app.reseam.bundle.openHttp
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.send
import java.io.IOException
import java.net.HttpURLConnection
import java.util.concurrent.Executors
import org.json.JSONException
import org.json.JSONObject

private const val API = "https://youtubei.googleapis.com/youtubei/v1"
private const val TIMEOUT_MILLISECONDS = 5_000

// The app's own client needs its attestation to browse; any WEB release answers public lookups,
// and old ones keep working for years.
internal const val WEB = """"clientName":"WEB","clientVersion":"2.20250101.00.00""""
private const val CLIENT = """{"client":{$WEB}}"""

/** Asks YouTube for public data the app does not hand to patches. */
internal object InnerTube {
    private val executor = Executors.newSingleThreadExecutor()

    /** Hands [result] what [read] returns, null when it fails, on the main thread. */
    fun lookup(result: (String?) -> Unit, read: () -> String?) {
        executor.execute {
            val value = readOrNull(read)?.ifEmpty { null }
            postToMainThread { result(value) }
        }
    }

    fun <T> readOrNull(read: () -> T?): T? =
        try {
            read()
        } catch (e: IOException) {
            Logger.warn(e) { "InnerTube lookup failed" }
            null
        } catch (e: JSONException) {
            Logger.warn(e) { "InnerTube lookup returned unreadable JSON" }
            null
        }

    fun request(endpoint: String, fields: String, body: JSONObject, client: String = CLIENT): JSONObject =
        openHttp("$API/$endpoint?prettyPrint=false&fields=$fields") {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MILLISECONDS
            readTimeout = TIMEOUT_MILLISECONDS
            setRequestProperty("Content-Type", "application/json")
            send(body.put("context", JSONObject(client)).toString().toByteArray())
            if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP $responseCode")
            JSONObject(inputStream.bufferedReader().use { it.readText() })
        }
}

internal fun JSONObject.objectsNamed(name: String): List<JSONObject> = descendants().mapNotNull { it.optJSONObject(name) }.toList()
