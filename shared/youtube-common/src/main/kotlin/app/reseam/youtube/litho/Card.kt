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
private val LOCKUP_DETAILS = listOf(18, 1, 21)
private val LOCKUP_TITLE = LOCKUP_DETAILS + listOf(8178, 1, 1)

/** What a thumbnail has drawn over it: the path to it, and its fields for the length and for how much was watched. */
private class Overlay(val path: List<Int>, val length: List<Int>, val progress: Int)

private fun thumbnail(vararg path: Int) = Overlay(path.toList(), length = listOf(2), progress = 5)

private val LOCKUP_OVERLAY = thumbnail(18, 1, 1)

/** The kinds of cards that stand for one video or playlist. [element] is the path to the card's data in a tree rooted at [tree]. */
enum class Card(val tree: String, val element: List<Int>, private val tap: List<Int>, private val title: List<Int>, private val overlay: Overlay?) {
    NEW_LOCKUP("lockup", ROOT + 413471385, listOf(1, 8179, 997), listOf(1, 8179, 3, 8178, 1, 1), Overlay(listOf(1, 8179, 2, 1036, 2, 1214), length = listOf(4, 1128, 2), progress = 2)),
    LOCKUP("video_lockup_with_attachment", LOCKUP_ELEMENT, LOCKUP_TAP, LOCKUP_TITLE, LOCKUP_OVERLAY),
    PLAYLIST_ROW("swipeable_row", ROOT + listOf(33558690, 6, 36905, 1) + LOCKUP_ELEMENT, LOCKUP_TAP, LOCKUP_TITLE, LOCKUP_OVERLAY),
    COMPACT_VIDEO("compact_video", ROOT + 232971250, listOf(25, 3), listOf(25, 1, 2, 1), thumbnail(25, 1, 1)),
    SHELF_VIDEO("video_card", ROOT + 232903841, listOf(1, 6), listOf(1, 1, 2, 1), thumbnail(1, 1, 1)),
    SHORT("shorts_video_cell", ROOT + 519005951, listOf(17, 6), listOf(17, 22, 1, 1), overlay = null);

    /** What a tap on the card does, or null when it opens no video or playlist. */
    fun tap(tree: ByteArray): CardTap? {
        val command = bytesInElement(tree, element + tap) ?: return null
        val fields = ProtoTree.messages(command).firstOrNull { found -> TARGETS.any { found.fields.bytes(it) != null } }?.fields ?: return null
        val watch = fields.bytes(Endpoints.WATCH)
        return CardTap(
            videoId = (watch ?: fields.bytes(Endpoints.REEL_WATCH))?.let { Proto.string(it, VIDEO_ID) },
            playlistId = watch?.let { Proto.string(it, Endpoints.WATCH_PLAYLIST_ID) },
            isShort = watch == null,
        )
    }

    fun title(tree: ByteArray): String? = bytesInElement(tree, element + title)?.decodeToString()

    /** Null for a video that is live or yet to start, and for a playlist. */
    fun lengthSeconds(tree: ByteArray): Long? =
        overlay?.let { bytesInElement(tree, element + it.path + it.length) }?.decodeToString()?.let(::seconds)

    fun withoutProgress(tree: ByteArray): ByteArray {
        if (overlay == null) return tree
        return ProtoTree.rewriteAt(tree, element + overlay.path) { Proto.replace(it, mapOf(overlay.progress to null)) }
    }

    companion object {
        private val NEW_LOCKUP_CONTENT_ID = NEW_LOCKUP.element + listOf(1, 8179, 4)
        private val TARGETS = listOf(Endpoints.WATCH, Endpoints.REEL_WATCH)
        // Both endpoints start with the video.
        private const val VIDEO_ID = Endpoints.WATCH_VIDEO_ID

        /** From the element of a [LOCKUP] or a [PLAYLIST_ROW] to its lines. */
        val LOCKUP_LINES = LOCKUP_DETAILS + CardLines.LINES

        /** The id of what a [NEW_LOCKUP] stands for: a video, or a playlist even when a tap starts one of its videos. */
        fun contentId(tree: ByteArray): String? = bytesInElement(tree, NEW_LOCKUP_CONTENT_ID)?.decodeToString()

        // The badge counts hours, minutes and seconds in the same digits in every language: "1:02:03", "25:42".
        private fun seconds(badge: String): Long? =
            badge.split(':').map { it.toLongOrNull() ?: return null }.fold(0L) { total, part -> total * 60 + part }

        fun of(tree: ByteArray): Card? = identifierOf(tree)?.substringBefore(".e")?.let { name -> entries.firstOrNull { it.tree == name } }
    }
}

class CardTap(val videoId: String?, val playlistId: String?, val isShort: Boolean)
