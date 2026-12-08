// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DeezerProxy")

package app.reseam.deezer.proxy

import app.reseam.bundle.Logger
import app.reseam.deezer.settings.RegionSettings
import app.reseam.runtime.Export
import java.io.Closeable
import java.net.URI

private const val TOKEN_HEADER = "X-Installation-Token"
private const val ERROR_HEADER = "reseam-proxy-error"
private val deezerHost = Regex("""^(?:[a-z0-9-]+\.)*deezer\.com$""")
private val credentialErrors = setOf("installation_unauthorized", "wrong_app")

@Export
fun install(interceptors: MutableList<Any?>?) {
    if (interceptors == null || interceptors.any { it is ProxyRoute }) return
    interceptors.add(ProxyRoute())
}

/** An OkHttp interceptor; the patch gives it the app's Interceptor type, whose intercept calls [intercept]. */
@Export
class ProxyRoute

/** Sends Deezer's API calls through the proxy where Deezer has no service, and straight to Deezer when the proxy fails. */
@Export
fun intercept(chain: Any): Any {
    val request = request(chain)
    val target = proxyUrl(request) ?: return proceed(chain, request)
    return throughProxy(chain, request, target) ?: proceed(chain, request)
}

private fun proxyUrl(request: Any): String? {
    if (!RegionSettings.routeThroughProxy.value || requestHeader(request, "Upgrade") != null) return null
    val url = URI(url(request))
    if (url.scheme != "https" || url.port != -1 || !deezerHost.matches(url.host) || !DeezerRegion.isClosed()) return null
    return "${PROXY_API}deezer/${url.host}${url.rawPath.ifEmpty { "/" }}${url.rawQuery?.let { "?$it" }.orEmpty()}"
}

private fun throughProxy(chain: Any, request: Any, target: String): Any? {
    val credential = ProxyCredential.current() ?: return null
    val response = proceed(chain, reroute(request, target, TOKEN_HEADER, credential))
    val error = proxyError(response, target) ?: return response
    if (error !in credentialErrors) return null
    ProxyCredential.discard(credential)
    val retry = proceed(chain, reroute(request, target, TOKEN_HEADER, ProxyCredential.current() ?: return null))
    return retry.takeIf { proxyError(it, target) == null }
}

private fun proxyError(response: Any, target: String): String? {
    val error = responseHeader(response, ERROR_HEADER) ?: return null
    (response as Closeable).close()
    Logger.info { "Proxy refused ${URI(target).path}: $error" }
    return error
}

@Export
external fun request(chain: Any): Any

@Export
external fun proceed(chain: Any, request: Any): Any

@Export
external fun url(request: Any): String

@Export
external fun requestHeader(request: Any, name: String): String?

@Export
external fun responseHeader(response: Any, name: String): String?

/** The request sent to [url] instead, with the header [name] set to [value]. */
@Export
external fun reroute(request: Any, url: String, name: String, value: String): Any
