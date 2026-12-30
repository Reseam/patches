// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NetworkProxy")

package app.reseam.youtubemusic.network

import android.net.ProxyInfo
import app.reseam.runtime.Export
import app.reseam.youtube.core.showToast
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

private val server: InetSocketAddress? by lazy {
    YouTubeMusicSettings.networkProxy.value.trim().ifEmpty { null }?.let(::parseServer)
}

/** Sends the requests of the app and of its extensions through the proxy. Runs before the app makes any. */
@Export
fun initialize() {
    val server = server ?: return
    // Cronet and WebView start with these. Android overwrites them when the network's own proxy changes.
    for (scheme in listOf("http", "https")) {
        System.setProperty("$scheme.proxyHost", server.hostString)
        System.setProperty("$scheme.proxyPort", server.port.toString())
    }
    ProxySelector.setDefault(FixedProxy(Proxy(Proxy.Type.HTTP, server)))
}

/** What the app takes for the network's own proxy, which it asks for again when that changes. */
@Export
fun networkProxy(original: ProxyInfo?): ProxyInfo? =
    server?.let { ProxyInfo.buildDirectProxy(it.hostString, it.port) } ?: original

private fun parseServer(address: String): InetSocketAddress? {
    val port = address.substringAfterLast(':').toIntOrNull()?.takeIf { it in 1..65535 }
    val host = address.substringBeforeLast(':').removePrefix("http://")
    if (port != null && host.isNotEmpty()) return InetSocketAddress.createUnresolved(host, port)
    showToast(YouTubeMusicStrings.networkProxyInvalid)
    return null
}

private class FixedProxy(proxy: Proxy) : ProxySelector() {
    private val proxies = listOf(proxy)

    override fun select(uri: URI): List<Proxy> =
        if (uri.host == "localhost" || uri.host == "127.0.0.1") listOf(Proxy.NO_PROXY) else proxies

    override fun connectFailed(uri: URI, address: SocketAddress, error: IOException) = Unit
}
