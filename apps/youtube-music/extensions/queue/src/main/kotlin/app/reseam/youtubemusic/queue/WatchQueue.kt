// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.queue

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.bytes

private val QUEUE = listOf(7, 125354411, 7, 91700600, 1, 58174010, 4, 278751218, 1, 50631000)
private val NEXT_PAGE = listOf(8, 50631000)
private const val ENTRIES = 2
private const val PLAYLIST_ID = 5
private const val CONTINUATIONS = 15

/** The queue a watch next response starts. An entry is a track, or a pair of its song and its music video. */
object WatchQueue {
    const val TRACK = 51779701
    const val PAIR = 206848145
    const val PAIR_FIRST = 1
    const val PAIR_SECOND = 2

    fun entries(response: ByteArray): List<ByteArray> =
        ProtoTree.bytesAt(response, QUEUE)?.let(::entriesOf).orEmpty()

    fun playlistId(response: ByteArray): String? =
        (ProtoTree.bytesAt(response, QUEUE) ?: ProtoTree.bytesAt(response, NEXT_PAGE))?.let { Proto.string(it, PLAYLIST_ID) }

    /** Leaves out the entries that [keep] turns down, never the one the queue starts with. */
    fun filterEntries(response: ByteArray, keep: (ByteArray) -> Boolean): ByteArray {
        var isStart = true
        val firstPage = ProtoTree.rewriteAt(response, QUEUE) { queue ->
            filter(queue) { entry -> isStart.also { isStart = false } || keep(entry) }
        }
        return ProtoTree.rewriteAt(firstPage, NEXT_PAGE) { filter(it, keep) }
    }

    /** The tracks after the one the queue starts with, or all of a later page. */
    fun upcoming(response: ByteArray): List<QueueTrack> =
        (entries(response).drop(1) + ProtoTree.bytesAt(response, NEXT_PAGE)?.let(::entriesOf).orEmpty()).mapNotNull(QueueTrack::first)

    fun withoutNextPage(response: ByteArray): ByteArray =
        ProtoTree.rewriteAt(response, QUEUE) { Proto.replace(it, mapOf(CONTINUATIONS to null)) }

    fun rewriteEntries(response: ByteArray, rewrite: (ByteArray) -> ByteArray): ByteArray =
        ProtoTree.rewriteAt(response, QUEUE + ENTRIES, rewrite)

    private fun entriesOf(queue: ByteArray): List<ByteArray> = Proto.fields(queue).filter { it.number == ENTRIES }.mapNotNull { it.bytes }

    private fun filter(queue: ByteArray, keep: (ByteArray) -> Boolean): ByteArray =
        Proto.rewriteLength(queue) { number, value -> value.takeIf { number != ENTRIES || keep(value) } }
}

class QueueTrack private constructor(renderer: ByteArray, watch: ByteArray) {
    val cover = Proto.bytes(renderer, COVER)
    val videoId = Proto.string(watch, Endpoints.WATCH_VIDEO_ID)
    val playlistId = Proto.string(watch, Endpoints.WATCH_PLAYLIST_ID)
    val position = Proto.number(watch, WATCH_POSITION, 0).toInt()
    val kind = ProtoTree.bytesAt(watch, WATCH_KIND)?.let { Proto.number(it, KIND, 0) }
    val title = ProtoTree.bytesAt(renderer, TITLE)?.decodeToString()
    val length = ProtoTree.bytesAt(renderer, LENGTH)?.decodeToString()
    val artistId by lazy {
        ProtoTree.messages(renderer)
            .mapNotNull { message -> message.fields.bytes(Endpoints.BROWSE)?.let { Proto.string(it, Endpoints.BROWSE_ID) } }
            .firstOrNull { it.startsWith(CHANNEL) }
    }

    companion object {
        const val COVER = 3
        const val KIND = 2
        const val KIND_SONG = 1L
        const val KIND_VIDEO = 2L
        const val KIND_UPLOAD = 3L
        val WATCH = listOf(7, Endpoints.WATCH)
        val WATCH_KIND = listOf(136656028, 136657325)
        private const val WATCH_POSITION = 3
        private val TITLE = listOf(1, 1, 1)
        private val LENGTH = listOf(4, 1, 1)
        private const val CHANNEL = "UC"

        /** The track in an [entry], null for a pair. */
        fun of(entry: ByteArray): QueueTrack? = Proto.bytes(entry, WatchQueue.TRACK)?.let(::read)

        fun read(renderer: ByteArray): QueueTrack? = ProtoTree.bytesAt(renderer, WATCH)?.let { QueueTrack(renderer, it) }

        /** The track an [entry] starts with, a pair's first. */
        fun first(entry: ByteArray): QueueTrack? =
            of(entry) ?: ProtoTree.bytesAt(entry, listOf(WatchQueue.PAIR, WatchQueue.PAIR_FIRST))?.let(::of)
    }
}
