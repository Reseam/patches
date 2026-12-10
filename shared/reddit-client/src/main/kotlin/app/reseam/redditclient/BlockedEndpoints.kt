// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BlockedEndpoints")

package app.reseam.redditclient

import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import java.io.IOException
import java.net.URLDecoder

internal enum class BlockedEndpoint {
    MoreChildren,
    Info,
    ById,
}

internal fun blockedEndpoint(uri: Uri): BlockedEndpoint? {
    if (uri.host?.endsWith("reddit.com") != true) return null
    val path = uri.pathSegments.map { it.removeSuffix(".json") }
    return when {
        path.takeLast(2) == listOf("api", "morechildren") -> BlockedEndpoint.MoreChildren
        path.takeLast(2) == listOf("api", "info") -> BlockedEndpoint.Info
        path.firstOrNull() == "by_id" -> BlockedEndpoint.ById
        else -> null
    }
}

// Without an answer the app sends its own request and handles Reddit's refusal, such as refreshing an expired token.
internal fun answer(endpoint: BlockedEndpoint, uri: Uri, form: Map<String, String>, authorization: String): String? {
    val api = RedditApi(HttpFetch(userAgent()), authorization)
    val params = uri.queryParameterNames.associateWith { uri.getQueryParameter(it).orEmpty() } + form
    return try {
        when (endpoint) {
            BlockedEndpoint.MoreChildren -> MoreChildren(api, params).answer()
            BlockedEndpoint.Info -> Posts(api, params["id"].orEmpty().split(','), params).answer()
            BlockedEndpoint.ById -> Posts(api, uri.pathSegments[1].split(','), params).answer()
        }?.toString()
    } catch (e: IOException) {
        Logger.warn(e) { "Could not answer $uri" }
        null
    }
}

internal fun formFields(body: String): Map<String, String> =
    body.split('&').filter(String::isNotEmpty).associate { field ->
        val parts = field.split('=', limit = 2).map { URLDecoder.decode(it, "UTF-8") }
        parts[0] to parts.getOrElse(1) { "" }
    }

@Export
fun answer(url: String, form: Map<String, String>?, headers: Map<String, String>?): String? {
    val uri = Uri.parse(url)
    val endpoint = blockedEndpoint(uri) ?: return null
    val authorization = headers?.get("Authorization") ?: return null
    return answer(endpoint, uri, form.orEmpty(), authorization)
}
