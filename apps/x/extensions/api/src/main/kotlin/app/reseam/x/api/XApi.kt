// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("XApi")

package app.reseam.x.api

import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import java.util.concurrent.CopyOnWriteArrayList
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject

internal const val API_HOST = "api.x.com"
private val JSON = "application/json".toMediaType()
private val rewriters = CopyOnWriteArrayList<GraphqlRewriter>()
private val observers = CopyOnWriteArrayList<GraphqlObserver>()
private val responders = CopyOnWriteArrayList<ApiResponder>()
private val apiObservers = CopyOnWriteArrayList<ApiObserver>()

fun register(rewriter: GraphqlRewriter) {
    rewriters.addIfAbsent(rewriter)
}

fun register(observer: GraphqlObserver) {
    observers.addIfAbsent(observer)
}

fun register(responder: ApiResponder) {
    responders.addIfAbsent(responder)
}

fun register(observer: ApiObserver) {
    apiObservers.addIfAbsent(observer)
}

@Export
fun install(builder: OkHttpClient.Builder?) {
    if (builder == null || builder.interceptors().any { it is XApiInterceptor }) return
    builder.addInterceptor(XApiInterceptor)
}

/** The bytes a request sends. Filled in by the patch, since it writes them through the app's own okio. */
@Export
external fun requestBytes(body: RequestBody): ByteArray

private object XApiInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.host != API_HOST) return chain.proceed(request)
        if (request.url.isGraphql) rememberAccount(chain.call())
        val apiRequest = ApiRequest(request.url.encodedPath, request.url.queryParameter("variables")) { request.body?.let(::requestBytes) }
        val response = answer(request, apiRequest) ?: chain.proceed(request)
        return if (request.url.isGraphql) rewrite(apiRequest, response) else watch(request, response)
    }

    private fun answer(request: Request, apiRequest: ApiRequest): Response? {
        val enabled = responders.filter { it.isEnabled && it.answers(apiRequest) }
        val body = enabled.firstNotNullOfOrNull { it.guarded(apiRequest.path, null) { it.respond(apiRequest) } } ?: return null
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody(JSON))
            .build()
    }

    private fun rewrite(request: ApiRequest, response: Response): Response {
        val enabled = rewriters.filter { it.isEnabled }.sortedBy { it.stage }
        val watching = observers.filter { it.isEnabled }
        if (enabled.isEmpty() && watching.isEmpty() || !response.isJson) return response
        val type = response.body.contentType()
        val graphql = GraphqlResponse(request, response.body.string())
        val changed = enabled.map { it.guarded(graphql.operation, false) { it.rewrite(graphql) } }.any { it }
        watching.forEach { it.guarded(graphql.operation, Unit) { it.observe(graphql) } }
        val body = if (changed) graphql.json.toString() else graphql.body
        return response.newBuilder().body(body.toResponseBody(type)).build()
    }

    private fun watch(request: Request, response: Response): Response {
        val watching = apiObservers.filter { it.isEnabled && request.url.encodedPath.startsWith(it.path) }
        if (watching.isEmpty() || !response.isJson) return response
        val type = response.body.contentType()
        val body = response.body.string()
        watching.forEach { it.guarded(it.path, Unit) { it.observe(JSONObject(body)) } }
        return response.newBuilder().body(body.toResponseBody(type)).build()
    }

    private inline fun <T> Any.guarded(on: String, fallback: T, block: () -> T): T =
        runCatching(block)
            .onFailure {
                Logger.error(it) { "${this::class.simpleName} failed on $on" }
                if (it is RequestFailure) throw it
            }
            .getOrDefault(fallback)

    private val HttpUrl.isGraphql: Boolean
        get() = encodedPath.startsWith("/graphql/")

    private val Response.isJson: Boolean
        get() = code == 200 && body.contentType()?.subtype == "json"
}
