// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.history.MessageArchive
import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.ui.Copy
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewProps
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.paragraphs
import app.reseam.discord.phoenix.ui.record
import app.reseam.discord.phoenix.ui.spans
import app.reseam.discord.phoenix.wire

private const val MAX_MESSAGES = 1000
private const val MAX_EDITS = 3
private const val QUOTE_BAR_WIDTH = 4.0
private const val QUOTE_GAP = 8.0
private const val QUOTE_BAR_ALPHA = 0x66000000L

// Up to three earlier versions of an edited message under its text, newest first, quoted the way
// Discord draws a blockquote: muted text beside a bar.
internal class EditHistory(private val archive: MessageArchive) {
    private val shown = object : LinkedHashMap<String, String>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>) = size > MAX_MESSAGES
    }

    init {
        Messages.edit { message -> if (record(message.id, message.content)) Views.refresh() }
        Views.append(MessageContent) { content, message -> archive.edits(message).ifEmpty { null }?.let { history(content, it.asReversed()) } }
    }

    // A copy of the message's text in the muted color of Discord's timestamps, which its quotes share.
    private fun history(content: View, edits: List<String>): Copy? {
        val text = content.find(TEXT) ?: return null
        val muted = mutedColor(text) ?: return null
        val quoted = edits.joinToString("\n")
        return copy(text) {
            edit(text) {
                accessibilityLabel = quoted
                spans = listOf(textSpan(quoted, muted))
                paragraphs = listOf(quote(quoted.length, muted and 0xFFFFFFL or QUOTE_BAR_ALPHA))
            }
        }
    }

    private fun quote(length: Int, bar: Long) = ViewProps.Paragraph(
        record(
            "kind" to wire("quote"),
            "start" to wire(0),
            "end" to wire(length),
            "color" to wire(bar),
            "width" to wire(QUOTE_BAR_WIDTH),
            "gap" to wire(QUOTE_GAP),
        ),
    )

    // Whether [text] is an edit of what the message showed before.
    private fun record(id: String, text: String): Boolean {
        val before = synchronized(shown) { shown.put(id, text) }
        if (before == null || before == text) return false
        archive.setEdits(id, (archive.edits(id) + before).takeLast(MAX_EDITS))
        return true
    }
}
