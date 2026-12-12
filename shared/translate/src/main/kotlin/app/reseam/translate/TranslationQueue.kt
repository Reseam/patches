// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.translate

import android.content.Context
import java.io.IOException
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

sealed interface Translation {
    /** The text is in the device language already. */
    data object Unneeded : Translation

    /** Its language was not detected, or the service cannot translate it. */
    data object Unavailable : Translation

    data class Translated(val from: String, val text: String) : Translation
}

/**
 * Translates texts into the device language with the [service] chosen at the time. Each text's
 * language is detected on the device, and texts asked for while a request runs go out together in as
 * few requests as the service allows. A failed request fails its texts' futures.
 */
class TranslationQueue(private val context: Context, private val service: () -> TranslationService) {
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "Reseam-Translate").apply { isDaemon = true } }
    private val waiting = LinkedHashMap<String, CompletableFuture<Translation>>()

    fun translate(text: String): CompletableFuture<Translation> {
        val translation = synchronized(waiting) { waiting.getOrPut(text) { CompletableFuture() } }
        worker.execute(::drain)
        return translation
    }

    private fun drain() {
        val texts = synchronized(waiting) { waiting.toMap().also { waiting.clear() } }
        if (texts.isEmpty()) return
        val service = service()
        val to = engineLanguage(Locale.getDefault())
        val languages = service.languages()
        if (languages == null) {
            texts.values.forEach { it.completeExceptionally(IOException("${service.name} languages are unavailable")) }
            return
        }
        val keys = mutableMapOf<TranslationKey, CompletableFuture<Translation>>()
        texts.forEach { (text, translation) ->
            val from = context.detectLanguage(text)
            when {
                from == to -> translation.complete(Translation.Unneeded)
                from == null || from !in languages || to !in languages -> translation.complete(Translation.Unavailable)
                else -> keys[TranslationKey(from, to, text)] = translation
            }
        }
        service.requests(keys.keys).forEach { request ->
            runCatching { service.translate(request) }.fold(
                onSuccess = { translated -> translated.forEach { (key, text) -> keys.getValue(key).complete(Translation.Translated(key.from, text)) } },
                onFailure = { error -> request.forEach { keys.getValue(it).completeExceptionally(error) } },
            )
        }
    }
}
