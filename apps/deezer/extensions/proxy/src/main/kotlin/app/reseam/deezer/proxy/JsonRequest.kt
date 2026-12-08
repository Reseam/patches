// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.deezer.proxy

import app.reseam.bundle.openHttp
import app.reseam.bundle.send
import org.json.JSONObject

private const val TIMEOUT_MS = 10_000

internal fun requestJson(url: String, body: JSONObject? = null): JSONObject =
    openHttp(url) {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        useCaches = false
        if (body != null) {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            send(body.toString().toByteArray())
        }
        check(responseCode in 200..299) { "HTTP $responseCode from $url" }
        JSONObject(inputStream.bufferedReader().use { it.readText() })
    }
