// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

/** The command of a like button, which names the video that a tree is about. */
object LikeCommand {
    private val VIDEO_ID = listOf(Endpoints.LIKE, 2, 1)

    /** The message around the first one in [tree]. */
    fun find(tree: ByteArray): ByteArray? = ProtoTree.messageWith(tree, Endpoints.LIKE)

    fun videoId(command: ByteArray): String? = ProtoTree.bytesAt(command, VIDEO_ID)?.decodeToString()
}
