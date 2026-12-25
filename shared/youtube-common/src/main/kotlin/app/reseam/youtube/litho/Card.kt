// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.bytes

private val ROOT = listOf(1, 168777401, 5)
private val LOCKUP_ELEMENT = ROOT + 232954548
private val LOCKUP_TAP = listOf(18, 4)

/** The kinds of cards that stand for one video or playlist. [element] is the path to the card's data in a tree rooted at [tree]. */
enum class Card(val tree: String, val element: List<Int>, private val tap: List<Int>) {
    NEW_LOCKUP("lockup", ROOT + 413471385, listOf(1, 8179, 997)),
    LOCKUP("video_lockup_with_attachment", LOCKUP_ELEMENT, LOCKUP_TAP),
    PLAYLIST_ROW("swipeable_row", ROOT + listOf(33558690, 6, 36905, 1) + LOCKUP_ELEMENT, LOCKUP_TAP),
    COMPACT_VIDEO("compact_video", ROOT + 232971250, listOf(25, 3)),
    SHORT("shorts_video_cell", ROOT + 519005951, listOf(17, 6));

    /** What a tap on the card does, or null when it opens no video or playlist. */
    fun tap(tree: ByteArray): CardTap? {
        val command = ProtoTree.bytesAt(tree, element + tap) ?: return null
        val fields = ProtoTree.messages(command).firstOrNull { found -> TARGETS.any { found.fields.bytes(it) != null } }?.fields ?: return null
        val watch = fields.bytes(Endpoints.WATCH)
        return CardTap(
            videoId = (watch ?: fields.bytes(Endpoints.REEL_WATCH))?.let { Proto.string(it, VIDEO_ID) },
            playlistId = watch?.let { Proto.string(it, Endpoints.WATCH_PLAYLIST_ID) },
            page = fields.bytes(ORIGIN)?.let { Proto.string(it, ORIGIN_PAGE) },
        )
    }

    companion object {
        private val TARGETS = listOf(Endpoints.WATCH, Endpoints.REEL_WATCH)
        // Both endpoints start with the video.
        private const val VIDEO_ID = Endpoints.WATCH_VIDEO_ID
        private const val ORIGIN = 2
        private const val ORIGIN_PAGE = 11

        fun of(tree: ByteArray): Card? = identifierOf(tree)?.substringBefore(".e")?.let { name -> entries.firstOrNull { it.tree == name } }
    }
}

/**
 * The lines under a card's title, each in [LINE] of the list at [LINES]. A line holds its parts as entries: the views
 * are the entry with an icon, and the age follows them.
 */
object CardLines {
    val LINES = listOf(8178, 3, 514549827)

    /** From the element of a new card to its lines. */
    val NEW_LOCKUP = listOf(1, 8179, 3) + LINES
    const val LINE = 1
    const val ENTRY = 1
    const val ENTRY_TEXT = 2
    const val ENTRY_ICON = 6
}

/** [page] is the browse id of the page the card was sent for. */
class CardTap(val videoId: String?, val playlistId: String?, val page: String?)
