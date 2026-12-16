// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Redgifs")

package app.reseam.redditclient

import android.net.Uri
import app.reseam.bundle.jsonObject
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject

private const val API_HOST = "api.redgifs.com"
private val PLAYLIST = Regex("https://$API_HOST/v2/gifs/([^/]+)/hd\\.m3u8")
private const val TEMPORARY_TOKEN = "https://api.redgifs.com/v2/auth/temporary"

// The anonymous token lasts a day; asking again an hour early keeps requests from meeting an expired one.
private const val TOKEN_LIFETIME_SECONDS = 23 * 60 * 60

// Redgifs closed the client-credentials sign-in the apps were built with, and its address lookup.
internal fun redgifsAnswer(uri: Uri, userAgent: String): String? =
    when (uri.path) {
        "/v2/oauth/client" -> redgifsToken(userAgent)
        "/info" -> jsonObject("remote-addr" to "").toString()
        else -> null
    }

internal fun isRedgifs(uri: Uri): Boolean = uri.host == API_HOST

/** The certificate pins an app sets for [host], without the ones for Redgifs, which has replaced its certificate. */
@Export
fun certificatePins(host: String?, pins: Array<String>): Array<String> = if (host == API_HOST) emptyArray() else pins

@Export
fun isRedgifsLink(url: String?): Boolean = url?.let(Uri::parse)?.host?.endsWith("redgifs.com") == true

/**
 * The playlist of the video a `/watch/<id>` or `/ifr/<id>` link shows, sound included, or null for any other link.
 * Redgifs serves it without a token.
 */
@Export
fun playlist(url: String?): String? {
    if (!isRedgifsLink(url)) return null
    val (page, id) = Uri.parse(url).pathSegments.takeIf { it.size >= 2 } ?: return null
    return if (page == "watch" || page == "ifr") "https://$API_HOST/v2/gifs/${id.lowercase()}/hd.m3u8" else null
}

/** The video a [playlist] address plays, or null for any other address. */
@Export
fun playlistVideo(url: String): String? = PLAYLIST.matchEntire(url)?.groupValues?.get(1)

private class AnonymousToken(val value: String, val expiresAt: Long)

private val anonymousTokens = ConcurrentHashMap<String, AnonymousToken>()

/** Redgifs' anonymous token, which only works with the [userAgent] that asked for it. */
@Export
fun anonymousToken(userAgent: String): String {
    val now = System.currentTimeMillis()
    anonymousTokens[userAgent]?.takeIf { now < it.expiresAt }?.let { return it.value }
    val value = JSONObject(HttpFetch(userAgent).get(TEMPORARY_TOKEN)).getString("token")
    anonymousTokens[userAgent] = AnonymousToken(value, now + TOKEN_LIFETIME_SECONDS * 1000L)
    return value
}

/** [anonymousToken] in the shape Redgifs' client-credentials sign-in answered. */
private fun redgifsToken(userAgent: String): String =
    jsonObject("access_token" to anonymousToken(userAgent), "token_type" to "Bearer", "expires_in" to TOKEN_LIFETIME_SECONDS)
        .toString()
