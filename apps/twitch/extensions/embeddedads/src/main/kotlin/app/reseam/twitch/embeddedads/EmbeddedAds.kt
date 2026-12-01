// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("EmbeddedAds")

package app.reseam.twitch.embeddedads

import app.reseam.runtime.Export
import app.reseam.twitch.settings.AdsSettings

private const val LIVE_PLAYLIST_PREFIX = "https://usher.ttvnw.net/api/"
private const val CHANNEL_PATH = "/channel/hls/"
private const val PLAYLIST_EXTENSION = ".m3u8"

// The proxy reads the playlist query from its path.
private const val PROXY_QUERY = "%3Fallow_source%3Dtrue%26allow_audio_only%3Dtrue%26fast_bread%3Dtrue"
private const val FALLBACK_MILLIS = 5 * 60 * 1000L
private const val NOT_FOUND = 404
private val proxyBaseUrl = Regex("https://[A-Za-z0-9.-]+(:[0-9]+)?(/[A-Za-z0-9._~/-]*)?")

// Playlists load from Twitch until then, so the player's retry after a proxy failure succeeds.
@Volatile
private var proxyPausedUntil = 0L

@Export
fun playlistUrl(url: String?): String? {
    val channel = url?.let(::proxiedChannel) ?: return url
    return playlistPrefix() + channel + PLAYLIST_EXTENSION + PROXY_QUERY
}

// The proxy gets none of the player's headers, so none of its tokens.
// Request.setHeader puts each header into the map that getHeaders returns, so each call needs a new map.
@Export
fun playlistHeaders(url: String?, headers: Map<String, String>?): Map<String, String>? =
    if (url?.let(::proxiedChannel) != null) mutableMapOf() else headers

@Export
fun onResponse(status: Int, url: String?) {
    if (status >= 400 && status != NOT_FOUND && isProxied(url)) pauseProxy()
}

@Export
fun onFailure(url: String?) {
    if (isProxied(url)) pauseProxy()
}

/** The channel of a live playlist URL the proxy should serve, or null. */
private fun proxiedChannel(url: String): String? =
    if (AdsSettings.embeddedAdsMethod.value != "proxy" || System.currentTimeMillis() < proxyPausedUntil) null else channelOf(url)

/** The channel of a live playlist URL, or null. */
internal fun channelOf(url: String): String? {
    if (!url.startsWith(LIVE_PLAYLIST_PREFIX)) return null
    val channelPath = url.indexOf(CHANNEL_PATH, LIVE_PLAYLIST_PREFIX.length - 1)
    if (channelPath < 0) return null
    val channelStart = channelPath + CHANNEL_PATH.length
    val extension = url.indexOf(PLAYLIST_EXTENSION, channelStart)
    return if (extension > channelStart) url.substring(channelStart, extension) else null
}

/** The chosen proxy's playlist path; a custom value that is not an https base URL falls back to the default. */
private fun playlistPrefix(): String {
    val chosen = AdsSettings.embeddedAdsProxy.value
    val proxy = if (chosen == "custom") AdsSettings.customEmbeddedAdsProxy.value.trim().trimEnd('/') else chosen
    return (if (proxyBaseUrl.matches(proxy)) proxy else AdsSettings.embeddedAdsProxy.default) + "/playlist/"
}

private fun isProxied(url: String?): Boolean = url != null && url.startsWith(playlistPrefix())

private fun pauseProxy() {
    proxyPausedUntil = System.currentTimeMillis() + FALLBACK_MILLIS
}
