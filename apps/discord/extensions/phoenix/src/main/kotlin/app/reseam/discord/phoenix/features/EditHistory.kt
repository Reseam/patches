// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.ui.Copy
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewProps
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.color
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.spans

// Up to three earlier versions of an edited message, as Discord's own message text under it.
internal object EditHistory {
    private const val MAX_MESSAGES = 1000
    private const val MAX_EDITS = 3

    private class Shown(var text: String, val edits: MutableList<String> = mutableListOf())

    private val shown = object : LinkedHashMap<String, Shown>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Shown>) = size > MAX_MESSAGES
    }

    init {
        Messages.edit { message -> if (synchronized(shown) { record(message.id, message.content) }) Views.refresh() }
        Views.append(MessageContent) { content, message -> editsOf(message)?.let { history(content, it) } }
    }

    private fun editsOf(message: String) = synchronized(shown) { shown[message]?.edits?.toList() }?.ifEmpty { null }

    // A copy of the message's text, each edit under a label in the color of Discord's timestamps.
    private fun history(content: View, edits: List<String>): Copy? {
        val text = content.find(TEXT) ?: return null
        val label = Views.all(MessageTimestamp.match).firstOrNull()?.color ?: text.color
        return copy(text) {
            edit(text) {
                accessibilityLabel = edits.joinToString("\n")
                spans = edits.flatMapIndexed { index, old -> listOf(span("\nprevious edit ${index + 1}\n", label), span(old, text.color)) }
            }
        }
    }

    private fun span(text: String, color: Long?) = ViewProps.Span().also { span ->
        span.text = text
        span.color = color?.toDouble()
    }

    // Whether [text] is an edit of what the message showed before.
    private fun record(id: String, text: String): Boolean {
        val seen = shown.getOrPut(id) { Shown(text) }
        if (seen.text == text) return false
        seen.edits.add(0, seen.text)
        if (seen.edits.size > MAX_EDITS) seen.edits.removeAt(MAX_EDITS)
        seen.text = text
        return true
    }
}
