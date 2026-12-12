// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.translate

import java.io.IOException

data class TranslationKey(val from: String, val to: String, val text: String)

/** Translates one of [requests]' requests, each key to its translation. */
fun TranslationService.translate(request: List<TranslationKey>): Map<TranslationKey, String> {
    val key = request.first()
    val translations = translate(key.from, key.to, request.map { it.text })
    if (translations.size != request.size) throw IOException("Got ${translations.size} translations for ${request.size} texts")
    return request.zip(translations).toMap()
}

/** One request per language pair, within the service's limits on texts and bytes per request. */
fun TranslationService.requests(keys: Collection<TranslationKey>): List<List<TranslationKey>> =
    keys.groupBy { it.from to it.to }.values.flatMap(::withinLimits)

private fun TranslationService.withinLimits(keys: List<TranslationKey>): List<List<TranslationKey>> {
    val requests = mutableListOf<MutableList<TranslationKey>>()
    var bytes = 0
    keys.forEach { key ->
        val size = key.text.toByteArray().size
        val current = requests.lastOrNull()?.takeIf { it.size < maxTexts && bytes + size <= maxBytes }
        if (current == null) requests += mutableListOf(key) else current += key
        bytes = if (current == null) size else bytes + size
    }
    return requests
}
