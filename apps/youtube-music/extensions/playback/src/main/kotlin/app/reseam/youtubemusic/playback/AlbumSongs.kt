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
import app.reseam.youtubemusic.queue.QueueTrack
import app.reseam.youtubemusic.queue.WatchQueue
import java.util.concurrent.ConcurrentHashMap

private const val ALBUM_PLAYLIST = "OLAK5uy_"
private const val REMEMBERED_ALBUMS = 16

private const val SECOND_TRACK = 2
private const val WATCH_PRELOAD = 79857908

private val albums = LruCache<String, List<String>>(REMEMBERED_ALBUMS)
private val replacedVideos = ConcurrentHashMap.newKeySet<String>()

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
    val tracks = WatchQueue.entries(response).mapNotNull(QueueTrack::of)
    val album = tracks.firstOrNull { it.kind == QueueTrack.KIND_VIDEO && it.playlistId?.startsWith(ALBUM_PLAYLIST) == true }?.playlistId ?: return null
    val songs = songs(album) ?: return null
    if (tracks.any { it.playlistId == album && it.kind == QueueTrack.KIND_SONG && it.videoId != songs.getOrNull(it.position) }) {
        Logger.warn { "The songs of $album are in another order" }
        return null
    }
    val cover = tracks.firstOrNull { it.playlistId == album && it.kind == QueueTrack.KIND_SONG }?.cover
    return WatchQueue.rewriteEntries(response) { entry -> paired(entry, album, songs, cover) }
}

private fun songs(album: String): List<String>? =
    albums.get(album) ?: InnerTube.playlistVideoIds(album)?.also { albums.put(album, it) }

private fun paired(entry: ByteArray, album: String, songs: List<String>, cover: ByteArray?): ByteArray {
    val track = QueueTrack.of(entry) ?: return entry
    val song = songs.getOrNull(track.position)
    val videoId = track.videoId
    if (track.playlistId != album || track.kind != QueueTrack.KIND_VIDEO || videoId == null || song == null) return entry
    val video = checkNotNull(Proto.bytes(entry, WatchQueue.TRACK))
    replacedVideos += videoId
    val first = Proto.Writer().bytes(WatchQueue.TRACK, asSong(video, videoId, song, cover ?: videoCover(song)))
    val second = Proto.Writer().bytes(SECOND_TRACK, entry)
    return Proto.Writer()
        .message(WatchQueue.PAIR, Proto.Writer().message(WatchQueue.PAIR_FIRST, first).message(WatchQueue.PAIR_SECOND, second))
        .toByteArray()
}

/** The song's own picture, the album cover between bars. */
private fun videoCover(song: String): ByteArray {
    val image = Proto.Writer().string(1, "https://i.ytimg.com/vi/$song/maxresdefault.jpg").number(2, 1280).number(3, 720)
    return Proto.Writer().message(1, image).toByteArray()
}

private fun asSong(video: ByteArray, videoId: String, song: String, cover: ByteArray): ByteArray {
    val covered = Proto.replace(video, mapOf(QueueTrack.COVER to cover))
    val watched =
        ProtoTree.rewriteAt(covered, QueueTrack.WATCH) { watch ->
            ProtoTree.rewriteAt(Proto.replace(watch, mapOf(WATCH_PRELOAD to null)), QueueTrack.WATCH_KIND) { kind ->
                Proto.rewriteNumber(kind, QueueTrack.KIND) { QueueTrack.KIND_SONG }
            }
        }
    return ProtoTree.replaceStrings(watched, mapOf(videoId to song, "RDAMVM$videoId" to "RDAMVM$song"))
}
