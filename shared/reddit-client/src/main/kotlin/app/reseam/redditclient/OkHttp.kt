// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.redditclient

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody

fun OkHttpClient.Builder.addInterceptorOnce(interceptor: Interceptor) {
    if (interceptor !in interceptors()) addInterceptor(interceptor)
}

/** A response made here, for a request that never reaches the network. */
fun Request.respond(code: Int, message: String, body: ResponseBody): Response =
    Response.Builder()
        .request(this)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(message)
        .apply { body.contentType()?.let { header("Content-Type", it.toString()) } }
        .body(body)
        .build()
