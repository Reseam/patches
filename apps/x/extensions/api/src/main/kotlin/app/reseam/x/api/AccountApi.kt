// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.api

import java.io.IOException
import okhttp3.Call
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.internal.connection.RealCall
import org.json.JSONObject

private const val TOO_MANY_REQUESTS = 429

// X keeps a client for each account, whose interceptors sign what it sends.
@Volatile private var accountClient: OkHttpClient? = null

/** The account X last used its API for, only to tell accounts apart. */
val account: Any? get() = accountClient

internal fun rememberAccount(call: Call) {
    accountClient = (call as? RealCall)?.client ?: return
}

/** X's API refused a request. After too many of them, [retryAtMillis] is when it answers again. */
class ApiException(path: String, code: Int, val retryAtMillis: Long?) : IOException("$path answered HTTP $code")

fun Throwable.retryAt(pauseMs: Long): Long = (this as? ApiException)?.retryAtMillis ?: (System.currentTimeMillis() + pauseMs)

/** What X's API answers [account] at [path], asked for with X's own client. Blocks the calling thread. */
fun fetch(path: String, vararg query: Pair<String, String>): JSONObject {
    val client = accountClient ?: throw IOException("X has not used its API yet")
    val url = HttpUrl.Builder().scheme("https").host(API_HOST).encodedPath(path)
    query.forEach { (name, value) -> url.addQueryParameter(name, value) }
    return client.newCall(Request.Builder().url(url.build()).build()).execute().use { response ->
        if (!response.isSuccessful) throw ApiException(path, response.code, response.retryAtMillis)
        JSONObject(response.body.string())
    }
}

private val Response.retryAtMillis: Long?
    get() = if (code == TOO_MANY_REQUESTS) header("x-rate-limit-reset")?.toLongOrNull()?.times(1_000) else null
