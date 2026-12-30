// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import app.reseam.youtube.core.Proto

/** The lines under a card's title, each in [LINE] of the list at [LINES]. */
object CardLines {
    val LINES = listOf(8178, 3, 514549827)

    /** From the element of a new card to its lines. */
    val NEW_LOCKUP = listOf(1, 8179, 3) + LINES
    const val LINE = 1
    const val ENTRY_TEXT = 2
    private const val ENTRY = 1
    private const val ENTRY_ICON = 6

    /** Which entry of [line] is the age, right after the views and their icon; null when one text holds them all. */
    fun agePosition(line: ByteArray): Int? {
        val entries = Proto.fields(line).filter { it.number == ENTRY && it.wireType == Proto.WIRE_LENGTH }
        val views = entries.getOrNull(entries.lastIndex - 1) ?: return null
        return entries.lastIndex.takeIf { Proto.bytes(checkNotNull(views.bytes), ENTRY_ICON) != null }
    }

    /** Null removes an entry. */
    fun rewriteEntries(line: ByteArray, rewrite: (position: Int, entry: ByteArray) -> ByteArray?): ByteArray {
        var position = 0
        return Proto.rewriteLength(line) { number, value -> if (number == ENTRY) rewrite(position++, value) else value }
    }
}
