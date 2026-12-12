// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.ui.Copy
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.color
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.spans
import app.reseam.discord.translate.MessageTranslations
import app.reseam.discord.translate.ShownTranslation

private const val TRANSLATE_MESSAGE = "reseam.translate.message"
private const val TRANSLATE_CHAT = "reseam.translate.chat"
private const val ICON = "ic_mana_globe_earth"

// Translations under each message's text, and the message menu's Translate rows.
internal class Translations(private val translations: MessageTranslations) {
    private class Shown(val channel: String, val content: String)

    private val messages = MessageData { Shown(it.channelId, it.content) }

    init {
        translations.onTranslated { Views.refresh() }
        Views.append(MessageContent) { content, message ->
            messages[message]?.let { translations.shown(it.channel, message, it.content) }?.let { translation(content, it) }
        }
        MessageMenu.group { message ->
            messages[message]?.let { shown ->
                listOfNotNull(
                    translations.messageLabel(shown.channel, message, shown.content)?.let { MenuRow(TRANSLATE_MESSAGE, it, ICON) },
                    MenuRow(TRANSLATE_CHAT, translations.chatLabel(shown.channel), ICON),
                )
            }
        }
        MessageMenu.onPress(TRANSLATE_MESSAGE) { message -> messages[message]?.let { translations.toggleMessage(it.channel, message) } }
        MessageMenu.onPress(TRANSLATE_CHAT) { message -> messages[message]?.let { translations.toggleChat(it.channel) } }
    }

    // A copy of the message's text, its label in the muted color of Discord's timestamps.
    private fun translation(content: View, shown: ShownTranslation): Copy? {
        val text = content.find(TEXT) ?: return null
        return copy(text) {
            edit(text) {
                accessibilityLabel = listOfNotNull(shown.label, shown.text).joinToString("\n")
                spans = listOfNotNull(textSpan(shown.label, mutedColor(text)), shown.text?.let { textSpan("\n$it", text.color) })
            }
        }
    }
}
