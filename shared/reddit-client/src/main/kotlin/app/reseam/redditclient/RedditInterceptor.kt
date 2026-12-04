// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RedditInterceptor")

package app.reseam.redditclient

import android.net.Uri
import app.reseam.runtime.Export
import java.net.HttpURLConnection.HTTP_OK
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

private val JSON = "application/json".toMediaType()

@Export
fun installRedditAnswers(builder: OkHttpClient.Builder) {
    builder.addInterceptorOnce(RedditAnswers)
}

@Export
fun installRedgifsAnswers(builder: OkHttpClient.Builder) {
    builder.addInterceptorOnce(RedgifsAnswers)
    if (RedgifsIdentity !in builder.networkInterceptors()) builder.addNetworkInterceptor(RedgifsIdentity)
}

/** Written through the app's own okio, which only the patch can name. */
@Export
external fun requestBytes(body: RequestBody): ByteArray

private object RedditAnswers : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val uri = Uri.parse(request.url.toString())
        val endpoint = blockedEndpoint(uri) ?: return chain.proceed(request)
        val authorization = request.header("Authorization") ?: return chain.proceed(request)
        val form = request.body?.let { formFields(String(requestBytes(it))) }.orEmpty()
        return answer(endpoint, uri, form, authorization)?.let { request.answeredWith(it) } ?: chain.proceed(request)
    }
}

private object RedgifsAnswers : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val uri = Uri.parse(request.url.toString())
        val answer = if (isRedgifs(uri)) redgifsAnswer(uri, BROWSER_USER_AGENT) else null
        return answer?.let { request.answeredWith(it) } ?: chain.proceed(request)
    }
}

// Redgifs ties a token to the user agent that asked for it, and an app may hold a token Redgifs no longer serves video
// to. Every Redgifs request leaves with one user agent and its anonymous token, set after the app's own interceptors.
private object RedgifsIdentity : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isRedgifs(Uri.parse(request.url.toString()))) return chain.proceed(request)
        return chain.proceed(
            request.newBuilder()
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Authorization", "Bearer ${anonymousToken(BROWSER_USER_AGENT)}")
                .build(),
        )
    }
}

private fun Request.answeredWith(json: String): Response = respond(HTTP_OK, "OK", json.toResponseBody(JSON))
