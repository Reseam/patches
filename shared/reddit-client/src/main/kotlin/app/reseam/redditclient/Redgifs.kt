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
