// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.bytes

// The thumbnail can link another video too, a live channel's avatar ring; the card's own is in its tap command.
private const val LOCKUP = 232954548
private val DURATION = listOf(18, 1, 1, 2)
private val TAP_COMMAND = listOf(18, 4)
private const val METADATA = 8178
private val TITLE = listOf(1, 1)
private val FIRST_ROW = listOf(3, 514549827, 1, 1, 2, 1)

class VideoLockup private constructor(
    val videoId: String,
    val title: String?,
    val firstRow: String?,
    val durationSeconds: Long?,
) {
    companion object {
        const val TREE = "video_lockup_with_attachment"

        fun of(tree: ByteArray): VideoLockup? {
            val lockup = valueAnywhere(tree, LOCKUP) ?: return null
            val videoId = ProtoTree.bytesAt(lockup, TAP_COMMAND)
                ?.let { valueAnywhere(it, Endpoints.WATCH) }
                ?.let { Proto.string(it, Endpoints.WATCH_VIDEO_ID) } ?: return null
            val metadata = valueAnywhere(tree, METADATA)
            return VideoLockup(
                videoId,
                metadata?.let { textAt(it, TITLE) },
                metadata?.let { textAt(it, FIRST_ROW) },
                textAt(lockup, DURATION)?.let(::seconds),
            )
        }

        private fun valueAnywhere(tree: ByteArray, number: Int): ByteArray? =
            ProtoTree.messages(tree).firstNotNullOfOrNull { it.fields.bytes(number) }

        private fun textAt(message: ByteArray, path: List<Int>): String? = ProtoTree.bytesAt(message, path)?.decodeToString()

        // The badge counts hours, minutes and seconds in the same digits in every language: "1:02:03", "25:42".
        private fun seconds(badge: String): Long? =
            badge.split(':').map { it.toLongOrNull() ?: return null }.fold(0L) { total, part -> total * 60 + part }
    }
}
