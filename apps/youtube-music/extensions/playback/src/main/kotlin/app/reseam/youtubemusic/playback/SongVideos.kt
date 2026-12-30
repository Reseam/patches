// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SongVideos")

package app.reseam.youtubemusic.playback

import android.util.LruCache
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.MusicCatalog
import app.reseam.youtubemusic.queue.QueuePair
import app.reseam.youtubemusic.queue.QueueTrack
import java.lang.ref.WeakReference
import java.util.concurrent.Executors
import kotlin.math.abs

private const val REMEMBERED_LISTS = 50
private const val SAME_CUT_SECONDS = 10
private const val COVER_PIXELS = MusicCatalog.COVER_SIZE.toLong()
private val OFFICIAL = Regex("""[(\[]\s*official\b[^)\]]*[)\]]""", RegexOption.IGNORE_CASE)
private val NUMBER = Regex("""\p{Nd}+""")
private val PUNCTUATION = Regex("""[^\p{L}\p{M}\p{N}]+""")

private val lookups = Executors.newSingleThreadExecutor()
private val lists = LruCache<Pair<String, MusicCatalog.ArtistList>, List<MusicCatalog.Track>>(REMEMBERED_LISTS)

@Volatile private var switch = WeakReference<Any>(null)
@Volatile private var playing: Any? = null
@Volatile private var isPairing = false

/** Keeps the state behind the song and video switch of the player page. */
@Export
fun setSwitch(instance: Any) {
    switch = WeakReference(instance)
}

/** Looks for the music video of the song that starts, or the song of the video, and makes the queue's [entry] a pair of both. */
@Export
fun onTrack(queue: Any, entry: Any, renderer: ByteArray) {
    playing = entry
    lookups.execute {
        // Music that plays from a car or a widget has no player page, and so no switch.
        if (entry !== playing || switch.get() == null) return@execute
        val pair = pairOf(renderer) ?: return@execute
        postToMainThread {
            val shown = switch.get() ?: return@postToMainThread
            // The app's queue locks itself for every change.
            synchronized(queue) {
                isPairing = true
                replacePlaying(queue, entry, pair, shown)
                isPairing = false
            }
        }
    }
}

/** Whether the entry that the app announces is one that plays already. */
@Export
fun isPairing(): Boolean = isPairing

@Export external fun replacePlaying(queue: Any, entry: Any, pair: ByteArray, switch: Any)

private fun pairOf(renderer: ByteArray): ByteArray? {
    val track = QueueTrack.read(renderer) ?: return null
    val videoId = track.videoId ?: return null
    val isSong = track.kind == QueueTrack.KIND_SONG
    if (!isSong && track.kind != QueueTrack.KIND_VIDEO) return null
    val match = match(track, if (isSong) MusicCatalog.ArtistList.VIDEOS else MusicCatalog.ArtistList.SONGS) ?: return null
    val other =
        if (isSong) QueuePair.other(renderer, videoId, match.id, QueueTrack.KIND_VIDEO)
        else QueuePair.other(renderer, videoId, match.id, QueueTrack.KIND_SONG, QueuePair.cover(match.cover, COVER_PIXELS, COVER_PIXELS))
    return QueuePair.of(renderer, other, sharedMilliseconds(seconds(track.length.orEmpty()), seconds(match.length)))
}

private fun match(track: QueueTrack, list: MusicCatalog.ArtistList): MusicCatalog.Track? {
    val artist = track.artistId ?: return null
    val title = comparable(track.title ?: return null)
    val tracks = lists.get(artist to list) ?: MusicCatalog.artistTracks(artist, list)?.also { lists.put(artist to list, it) }
    return tracks?.firstOrNull { comparable(it.title) == title }
}

// Only a label such as (Official Video) may differ. Live, remix and a featured artist name another recording.
private fun comparable(title: String): String =
    title.replace(OFFICIAL, "").replace(PUNCTUATION, " ").trim().lowercase().ifEmpty { title }

// A video that is longer or shorter than its song has other parts, so a position means nothing in the other one.
private fun sharedMilliseconds(seconds: Long, otherSeconds: Long): Long =
    if (abs(seconds - otherSeconds) <= SAME_CUT_SECONDS) minOf(seconds, otherSeconds) * 1000 else 0

private fun seconds(length: String): Long = NUMBER.findAll(length).fold(0) { sum, part -> sum * 60 + part.value.toLong() }
