// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.count
import app.reseam.discord.phoenix.ui.first
import app.reseam.discord.phoenix.ui.src
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view

private val MESSAGE_IDS = listOf(MessageTimestamp, MessageAuthor, MessageAvatar, MessageContent)
private val MEDIA = listOf(VIDEO, IMAGE)

// A file's name comes before its size.
private val FILE_NAME = view { matching(TEXT); first(); precedes(TEXT) }
private val VOICE_SPEED = view { accessibilityId("voice-speed") }

// Phoenix draws an upload of this phone before Discord has it as a message, with its progress or its failure.
private val UNSENT = listOf(view { kind("ring") }, view { accessibilityIdStartingWith("failed-message-") })

/**
 * The message a chat row shows. A row continuing its author's group without text names none, and a file's name or size
 * can repeat, so it is known by its attachment's address or else by its place in the list.
 */
internal object ChatRows {
    fun messageOf(row: View): String? = (named(row) ?: placed(row))?.toString()

    private fun named(row: View): Long? = MESSAGE_IDS.firstNotNullOfOrNull { ids -> row.find(ids.match)?.let(ids::keyOf) }?.toLong() ?: addressed(row)

    // An attachment's address is its own message's, unless a forward of it shows it too.
    private fun addressed(row: View): Long? = if (row.isMessage) GivenMessages.showing(mediaOf(row)).singleOrNull() else null

    private fun placed(row: View): Long? {
        val list = row.parent?.takeIf { it.kind == "list" && row.isMessage } ?: return null
        val rows = list.children
        val at = rows.indexOfFirst { it.id == row.id }
        val above = (at - 1 downTo 0).firstNotNullOfOrNull { rows.namedAt(it) }
        val below = (at + 1..rows.lastIndex).firstNotNullOfOrNull { rows.namedAt(it) }
        val unnamed = rows.subList((above?.index ?: -1) + 1, below?.index ?: rows.size).filter { it.isMessage && UNSENT.none { unsent -> it.find(unsent) != null } }
        val place = unnamed.indexOfFirst { it.id == row.id }
        if (place < 0) return null
        val looks = unnamed.map(::look)
        val ends = below == null && (list.first ?: 0) + rows.size == list.count
        val messages = GivenMessages.reading {
            when {
                above != null && (below != null || ends) -> RowPlaces.between(above.value, below?.value, looks)
                above != null -> RowPlaces.below(above.value, looks)
                below != null || ends -> RowPlaces.above(below?.value, looks)
                else -> null
            }
        }
        return messages?.get(place)
    }

    private fun List<View>.namedAt(index: Int) = named(this[index])?.let { IndexedValue(index, it) }

    private fun look(row: View) = RowLook(
        row.findAll(FILE_NAME).mapNotNull { it.text },
        mediaOf(row).filterTo(HashSet()) { "/attachments/" in it },
        voiced = row.find(VOICE_SPEED) != null,
    )

    private fun mediaOf(row: View) = MEDIA.flatMap(row::findAll).mapNotNull { (it.src ?: it.uri)?.let(::mediaKey) }

    private val View.isMessage get() = accessibilityId == MESSAGE_ROW_ID
}
