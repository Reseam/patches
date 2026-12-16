// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.translate

import android.content.Context
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.translate.ChatModelTranslate
import app.reseam.translate.GoogleTranslate
import app.reseam.translate.ReseamTranslate
import app.reseam.translate.Translation
import app.reseam.translate.TranslationQueue
import app.reseam.translate.TranslationService
import java.io.File
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

private const val MAX_MESSAGES = 1000

// Code, links, custom emoji, mentions and timestamps stay as they are in the original above.
private val UNTRANSLATED = Regex("""```[\s\S]*?```|`[^`\n]*`|https?://\S+|<a?:\w+:\d+>|<(?:@[!&]?|#|/[^:>]+:)\d+>|<t:-?\d+(?::\w)?>""")
private val SPACES = Regex("""[ \t]+""")

private enum class Translator(val key: String, val service: () -> TranslationService) {
    Reseam("reseam", { ReseamTranslate }),
    Google("google", { GoogleTranslate }),
    Ai("ai", { DiscordSettings.run { ChatModelTranslate(aiTranslatorAddress.value, aiTranslatorKey.value, aiTranslatorModel.value) } }),
    ;

    companion object {
        val selected: TranslationService
            get() = entries.first { it.key == DiscordSettings.messageTranslator.value }.service()
    }
}

/** The line a message shows under its text, and the translation itself once there is one. */
class ShownTranslation(val label: String, val text: String?, val pending: Boolean)

/**
 * Translations of messages into the phone's language: the messages you translate, and every message
 * in the chats you translate. Both clients show them the same way.
 */
class MessageTranslations private constructor(context: Context) {
    private class Requested(val text: String, val translation: CompletableFuture<Translation>)

    private val queue = TranslationQueue(context) { Translator.selected }
    private val chats = TranslatedChats(File(context.filesDir, "reseam-patches/discord-translate/chats"))
    // A message's own choice wins over its chat's.
    private val chosen = ConcurrentHashMap<String, Boolean>()
    private val byMessage = object : LinkedHashMap<String, Requested>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Requested>) = size > MAX_MESSAGES
    }
    private val listeners = CopyOnWriteArrayList<(message: String) -> Unit>()

    fun onTranslated(listener: (message: String) -> Unit) {
        listeners += listener
    }

    fun isShown(channel: String, message: String) = chosen[message] ?: (channel in chats)

    /** Null when the message shows no translation. Asks for its translation the first time. */
    fun shown(channel: String, message: String, content: String): ShownTranslation? {
        val text = translatable(content)
        if (text.isEmpty() || !isShown(channel, message)) return null
        val translation = translation(message, text)
        val asked = chosen[message] == true
        return when {
            !translation.isDone -> ShownTranslation(DiscordStrings.translating, null, pending = true)
            translation.isCompletedExceptionally -> ShownTranslation(DiscordStrings.translationFailed, null, pending = false)
            else -> when (val result = translation.join()) {
                is Translation.Translated -> ShownTranslation(DiscordStrings.translatedFrom(languageName(result.from)), result.text, pending = false)
                Translation.Unneeded -> ShownTranslation(DiscordStrings.translationUnneeded, null, pending = false).takeIf { asked }
                Translation.Unavailable -> ShownTranslation(DiscordStrings.translationUnavailable, null, pending = false).takeIf { asked }
            }
        }
    }

    /** The menu's label for translating the message, or null for a message without text to translate. */
    fun messageLabel(channel: String, message: String, content: String): String? = when {
        translatable(content).isEmpty() -> null
        isShown(channel, message) -> DiscordStrings.showOriginal
        else -> DiscordStrings.translateMessage
    }

    fun chatLabel(channel: String): String =
        if (channel in chats) DiscordStrings.stopTranslatingChat else DiscordStrings.translateChat

    fun requested(message: String): CompletableFuture<Translation>? = synchronized(byMessage) { byMessage[message] }?.translation

    /** Whether the message shows its translation now. */
    fun toggleMessage(channel: String, message: String): Boolean {
        val shown = !isShown(channel, message)
        chosen[message] = shown
        forgetFailures()
        return shown
    }

    /** Whether the chat is translated now. */
    fun toggleChat(channel: String): Boolean {
        val translated = chats.toggle(channel)
        forgetFailures()
        return translated
    }

    private fun translation(message: String, text: String): CompletableFuture<Translation> {
        synchronized(byMessage) { byMessage[message]?.takeIf { it.text == text } }?.let { return it.translation }
        val translation = queue.translate(text)
        synchronized(byMessage) { byMessage[message] = Requested(text, translation) }
        translation.whenComplete { _, _ -> listeners.forEach { it(message) } }
        return translation
    }

    // Turning a translation on again retries the ones that failed.
    private fun forgetFailures() = synchronized(byMessage) { byMessage.values.removeAll { it.translation.isCompletedExceptionally } }

    private fun translatable(content: String) = UNTRANSLATED.replace(content, " ").replace(SPACES, " ").trim()

    private fun languageName(language: String) = Locale.forLanguageTag(language).getDisplayName(Locale.getDefault())

    companion object {
        @Volatile private var instance: MessageTranslations? = null

        fun of(context: Context): MessageTranslations =
            instance ?: synchronized(this) { instance ?: MessageTranslations(context.applicationContext).also { instance = it } }
    }
}
