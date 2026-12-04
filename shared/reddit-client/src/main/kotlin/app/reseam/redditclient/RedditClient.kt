// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RedditClient")

package app.reseam.redditclient

import android.net.Uri
import android.util.Base64
import app.reseam.runtime.Export

@Export external fun clientId(): String

@Export external fun redirectUri(): String

@Export external fun userAgent(): String

/** Credentials for Reddit's token endpoint. An installed app has no secret. */
@Export
fun basicAuthorization(): String = "Basic " + Base64.encodeToString("${clientId()}:".toByteArray(), Base64.NO_WRAP)

@Export
fun authorizeUrl(url: String): String = authorizeUri(Uri.parse(url)).toString()

@Export
fun authorizeUri(uri: Uri): Uri =
    uri.buildUpon().clearQuery().apply {
        for (name in uri.queryParameterNames) {
            val value = when (name) {
                "client_id" -> clientId()
                "redirect_uri" -> redirectUri()
                else -> uri.getQueryParameter(name)
            }
            appendQueryParameter(name, value)
        }
    }.build()
