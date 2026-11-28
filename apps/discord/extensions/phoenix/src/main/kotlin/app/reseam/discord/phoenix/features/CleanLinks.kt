// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import java.net.URLDecoder

private val SHARE_PARAMETERS: Map<String, Set<String>> = listOf(
    listOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be") to setOf("si", "feature"),
    listOf("reddit.com", "www.reddit.com", "old.reddit.com") to setOf("share_id"),
    listOf("instagram.com", "www.instagram.com") to setOf("igsh", "igshid"),
    listOf("twitter.com", "www.twitter.com", "x.com", "www.x.com") to setOf("s", "t"),
).flatMap { (hosts, names) -> hosts.map { it to names } }.toMap()

private val AD_PARAMETERS = setOf("gclid", "fbclid")
private val LINK = Regex("^(https?://)([^/?#]+)([^?#]*)(?:\\?([^#]*))?(#.*)?$", RegexOption.IGNORE_CASE)
private val URL = Regex("https?://[^\\s<>`\"']+", RegexOption.IGNORE_CASE)
private val TRAILING = Regex("[.,!?;]$")

internal fun cleanLinks(content: String): String = URL.replace(content) { match ->
    val url = withoutTrailing(match.value)
    clean(url) + match.value.substring(url.length)
}

private fun clean(url: String): String {
    val parts = LINK.matchEntire(url) ?: return url
    val (scheme, host, path, query, fragment) = parts.destructured
    val tracked = SHARE_PARAMETERS[host.lowercase()]
    if (tracked == null || query.isEmpty()) return url
    val pairs = query.split('&')
    val names = pairs.map(::parameterName)
    // A signed URL stops working when its query changes.
    if (names.any { it != null && isSigning(it) }) return url
    val kept = pairs.filterIndexed { index, _ ->
        val name = names[index]
        name == null || !(name.startsWith("utm_") || name in AD_PARAMETERS || name in tracked)
    }
    if (kept.size == pairs.size) return url
    return scheme + host + path + (if (kept.isEmpty()) "" else "?" + kept.joinToString("&")) + fragment
}

private fun parameterName(pair: String): String? =
    runCatching { URLDecoder.decode(pair.substringBefore('='), "UTF-8").lowercase() }.getOrNull()

private fun isSigning(name: String) = name == "signature" || name == "sig" || name == "token" || name.startsWith("x-amz-")

// Punctuation and unbalanced closing parentheses at the end belong to the sentence around the link.
private fun withoutTrailing(token: String): String {
    var url = token
    while (TRAILING.containsMatchIn(url) || (url.endsWith(")") && url.count { it == ')' } > url.count { it == '(' })) {
        url = url.dropLast(1)
    }
    return url
}
