// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AlbumSongs")

package app.reseam.youtubemusic.playback

import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.bundle.isMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.InnerTube
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import java.util.concurrent.ConcurrentHashMap

private const val ALBUM_PLAYLIST = "OLAK5uy_"
private const val REMEMBERED_ALBUMS = 16

private val QUEUE = listOf(7, 125354411, 7, 91700600, 1, 58174010, 4, 278751218, 1, 50631000)
private const val QUEUE_ENTRIES = 2

// An entry is a track, or a pair of its song and its music video.
private const val TRACK = 51779701
private const val PAIR = 206848145
private const val PAIR_FIRST = 1
private const val PAIR_SECOND = 2
private const val SECOND_TRACK = 2

private const val TRACK_COVER = 3
private val TRACK_WATCH = listOf(7, Endpoints.WATCH)
private const val WATCH_POSITION = 3
private const val WATCH_PRELOAD = 79857908
private val WATCH_KIND = listOf(136656028, 136657325)
private const val KIND = 2
private const val KIND_SONG = 1L
private const val KIND_VIDEO = 2L

private val albums = LruCache<String, List<String>>(REMEMBERED_ALBUMS)
private val replacedVideos = ConcurrentHashMap.newKeySet<String>()

private class Track(renderer: ByteArray, watch: ByteArray) {
    val cover = Proto.bytes(renderer, TRACK_COVER)
    val videoId = Proto.string(watch, Endpoints.WATCH_VIDEO_ID)
    val playlistId = Proto.string(watch, Endpoints.WATCH_PLAYLIST_ID)
    val position = Proto.number(watch, WATCH_POSITION, 0).toInt()
    val kind = ProtoTree.bytesAt(watch, WATCH_KIND)?.let { Proto.number(it, KIND, 0) }
}

@Export
fun startsInAlbum(command: ByteArray): Boolean {
    val watch = Proto.bytes(command, Endpoints.WATCH) ?: return false
    return Proto.string(watch, Endpoints.WATCH_PLAYLIST_ID)?.startsWith(ALBUM_PLAYLIST) == true
}

/** Whether a queue can wait for its album's songs to be looked up. */
@Export
fun canLookUp(): Boolean = !isMainThread()

/** Whether [withSongs] gave this music video's place to its song. */
@Export
fun isReplaced(videoId: String): Boolean = videoId in replacedVideos

/**
 * The [response] with the song added to each of an album's tracks that YouTube Music sends only as a music video, null
 * when there is none to add.
 */
@Export
fun withSongs(response: ByteArray): ByteArray? {
    val queue = ProtoTree.bytesAt(response, QUEUE) ?: return null
    val tracks = Proto.fields(queue).filter { it.number == QUEUE_ENTRIES }.mapNotNull { track(checkNotNull(it.bytes)) }
    val album = tracks.firstOrNull { it.kind == KIND_VIDEO && it.playlistId?.startsWith(ALBUM_PLAYLIST) == true }?.playlistId ?: return null
    val songs = songs(album) ?: return null
    if (tracks.any { it.playlistId == album && it.kind == KIND_SONG && it.videoId != songs.getOrNull(it.position) }) {
        Logger.warn { "The songs of $album are in another order" }
        return null
    }
    val cover = tracks.firstOrNull { it.playlistId == album && it.kind == KIND_SONG }?.cover
    return ProtoTree.rewriteAt(response, QUEUE) { entries ->
        Proto.rewriteLength(entries) { number, entry -> if (number == QUEUE_ENTRIES) paired(entry, album, songs, cover) else entry }
    }
}

private fun songs(album: String): List<String>? =
    albums.get(album) ?: InnerTube.playlistVideoIds(album)?.also { albums.put(album, it) }

private fun track(entry: ByteArray): Track? {
    val renderer = Proto.bytes(entry, TRACK) ?: return null
    return ProtoTree.bytesAt(renderer, TRACK_WATCH)?.let { Track(renderer, it) }
}

private fun paired(entry: ByteArray, album: String, songs: List<String>, cover: ByteArray?): ByteArray {
    val track = track(entry) ?: return entry
    val song = songs.getOrNull(track.position)
    if (track.playlistId != album || track.kind != KIND_VIDEO || track.videoId == null || song == null) return entry
    val video = checkNotNull(Proto.bytes(entry, TRACK))
    replacedVideos += track.videoId
    val first = Proto.Writer().bytes(TRACK, asSong(video, track.videoId, song, cover ?: videoCover(song)))
    return Proto.Writer()
        .message(PAIR, Proto.Writer().message(PAIR_FIRST, first).message(PAIR_SECOND, Proto.Writer().bytes(SECOND_TRACK, entry)))
        .toByteArray()
}

/** The song's own picture, the album cover between bars. */
private fun videoCover(song: String): ByteArray {
    val image = Proto.Writer().string(1, "https://i.ytimg.com/vi/$song/maxresdefault.jpg").number(2, 1280).number(3, 720)
    return Proto.Writer().message(1, image).toByteArray()
}

private fun asSong(video: ByteArray, videoId: String, song: String, cover: ByteArray): ByteArray {
    val covered = Proto.replace(video, mapOf(TRACK_COVER to cover))
    val watched =
        ProtoTree.rewriteAt(covered, TRACK_WATCH) { watch ->
            ProtoTree.rewriteAt(Proto.replace(watch, mapOf(WATCH_PRELOAD to null)), WATCH_KIND) { kind ->
                Proto.rewriteNumber(kind, KIND) { KIND_SONG }
            }
        }
    return ProtoTree.replaceStrings(watched, mapOf(videoId to song, "RDAMVM$videoId" to "RDAMVM$song"))
}
