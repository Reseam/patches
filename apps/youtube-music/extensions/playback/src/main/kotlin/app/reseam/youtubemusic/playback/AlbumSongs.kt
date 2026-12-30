// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AlbumSongs")

package app.reseam.youtubemusic.playback

import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.bundle.isMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.PublicPlaylists
import app.reseam.youtubemusic.queue.QueuePair
import app.reseam.youtubemusic.queue.QueueTrack
import app.reseam.youtubemusic.queue.WatchQueue
import java.util.concurrent.ConcurrentHashMap

private const val ALBUM_PLAYLIST = "OLAK5uy_"
private const val REMEMBERED_ALBUMS = 16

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
    albums.get(album) ?: PublicPlaylists.videoIds(album)?.also { albums.put(album, it) }

private fun paired(entry: ByteArray, album: String, songs: List<String>, cover: ByteArray?): ByteArray {
    val track = QueueTrack.of(entry) ?: return entry
    val song = songs.getOrNull(track.position)
    val videoId = track.videoId
    if (track.playlistId != album || track.kind != QueueTrack.KIND_VIDEO || videoId == null || song == null) return entry
    val video = checkNotNull(Proto.bytes(entry, WatchQueue.TRACK))
    replacedVideos += videoId
    val first = QueuePair.other(video, videoId, song, QueueTrack.KIND_SONG, cover ?: QueuePair.songCover(song))
    return Proto.Writer().bytes(WatchQueue.PAIR, QueuePair.of(first, video)).toByteArray()
}
