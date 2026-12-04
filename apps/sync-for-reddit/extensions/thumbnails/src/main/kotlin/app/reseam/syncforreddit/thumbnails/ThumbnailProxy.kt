// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThumbnailProxy")

package app.reseam.syncforreddit.thumbnails

import app.reseam.redditclient.addInterceptorOnce
import app.reseam.redditclient.respond
import app.reseam.runtime.Export
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

private const val PROXY_HOST = "ap.syncforreddit.com"

@Export
fun install(builder: OkHttpClient.Builder) {
    builder.addInterceptorOnce(ThumbnailRequests)
}

private object ThumbnailRequests : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url
        if (url.host != PROXY_HOST || url.encodedPath != "/image") return chain.proceed(request)
        val source = url.queryParameter("url") ?: return chain.proceed(request)
        val picture = Pictures.of(source) ?: return request.respond(HTTP_NOT_FOUND, "Not Found", "".toResponseBody(null))
        return chain.proceed(request.newBuilder().url(picture).build())
    }
}
