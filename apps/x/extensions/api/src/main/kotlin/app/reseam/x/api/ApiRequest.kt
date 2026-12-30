// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.api

import org.json.JSONObject

/** A request to one of X's API endpoints, its body read on first use. */
class ApiRequest(val path: String, urlVariables: String?, body: () -> ByteArray?) {
    val json: JSONObject? by lazy { body()?.let { JSONObject(String(it)) } }

    val operation: String get() = path.substringAfterLast('/')

    val variables: JSONObject? by lazy { (urlVariables ?: json?.optString("variables"))?.takeIf(String::isNotEmpty)?.let(::JSONObject) }
}

/** Reads the JSON X's REST API answers on the endpoints under [path]. Runs on OkHttp's thread. */
interface ApiObserver {
    val path: String
    val isEnabled: Boolean

    fun observe(answer: JSONObject)
}

/** Answers requests in place of X. */
interface ApiResponder {
    val isEnabled: Boolean

    fun answers(request: ApiRequest): Boolean

    /** The JSON body to answer with, or null to let the request go to X. */
    fun respond(request: ApiRequest): String?
}
