// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.redditclient

import app.reseam.bundle.openHttp
import java.io.IOException
import java.net.HttpURLConnection

const val BROWSER_USER_AGENT = "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 (KHTML, like Gecko) Mobile"

class HttpFetch(private val userAgent: String? = null) {
    fun get(url: String, authorization: String? = null): String =
        openHttp(url) {
            userAgent?.let { setRequestProperty("User-Agent", it) }
            authorization?.let { setRequestProperty("Authorization", it) }
            if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("$url answered $responseCode")
            inputStream.bufferedReader().use { it.readText() }
        }
}
