// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.queue

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree

private const val SECOND_TRACK = 2
private const val SHARED_PARTS = 3
private const val SHARED_PART = 1
private const val PART_LENGTH = 3
private const val WATCH_PRELOAD = 79857908

/** A song and its music video in one queue entry. It starts on the first, and the switch above the cover picks the other. */
object QueuePair {
    /** The switch keeps the position within the first [sharedMilliseconds], and otherwise starts over. */
    fun of(first: ByteArray, second: ByteArray, sharedMilliseconds: Long = 0): ByteArray =
        Proto.Writer()
            .message(WatchQueue.PAIR_FIRST) { bytes(WatchQueue.TRACK, first) }
            .message(WatchQueue.PAIR_SECOND) {
                message(SECOND_TRACK) { bytes(WatchQueue.TRACK, second) }
                if (sharedMilliseconds > 0) message(SHARED_PARTS) { message(SHARED_PART) { number(PART_LENGTH, sharedMilliseconds) } }
            }
            .toByteArray()

    /** [track], which plays [from], as the one that plays [to]. */
    fun other(track: ByteArray, from: String, to: String, kind: Long, cover: ByteArray? = null): ByteArray {
        val covered = if (cover == null) track else Proto.replace(track, mapOf(QueueTrack.COVER to cover))
        val watched =
            ProtoTree.rewriteAt(covered, QueueTrack.WATCH) { watch ->
                ProtoTree.rewriteAt(Proto.replace(watch, mapOf(WATCH_PRELOAD to null)), QueueTrack.WATCH_KIND) {
                    Proto.rewriteNumber(it, QueueTrack.KIND) { kind }
                }
            }
        return ProtoTree.replaceStrings(watched, mapOf(from to to, "RDAMVM$from" to "RDAMVM$to"))
    }

    /** The picture of [song], the album cover between bars. */
    fun songCover(song: String): ByteArray = cover("https://i.ytimg.com/vi/$song/maxresdefault.jpg", 1280, 720)

    fun cover(url: String, width: Long, height: Long): ByteArray =
        Proto.Writer().message(1) { string(1, url).number(2, width).number(3, height) }.toByteArray()
}
