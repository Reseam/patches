// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Mixes")

package app.reseam.youtubemusic.queue

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto

private const val MIX = "RD"
private const val CURATED_PLAYLIST = "RDCLAK"
private const val SONG_MIX = "RDAMVM"

@Volatile private var songTapped: String? = null

/** Remembers a song started by itself. Its command names no playlist, unlike one that starts a mix. */
@Export
fun onStart(command: ByteArray) {
    val watch = Proto.bytes(command, Endpoints.WATCH) ?: return
    songTapped = Proto.string(watch, Endpoints.WATCH_VIDEO_ID).takeIf { Proto.string(watch, Endpoints.WATCH_PLAYLIST_ID) == null }
}

/** The [response] without the mix that YouTube Music adds to a song started by itself, null when it has none. */
@Export
fun songOnly(response: ByteArray): ByteArray? {
    val song = songTapped ?: return null
    if (WatchQueue.playlistId(response) != SONG_MIX + song) return null
    return WatchQueue.withoutNextPage(WatchQueue.filterEntries(response) { false })
}

/** The [response] without music videos and uploads in a mix, null when it is no mix. */
@Export
fun songsInMix(response: ByteArray): ByteArray? {
    if (!isMix(response)) return null
    return WatchQueue.filterEntries(response) { QueueTrack.first(it)?.isVideo != true }
}

internal fun isMix(response: ByteArray): Boolean =
    WatchQueue.playlistId(response).orEmpty().let { it.startsWith(MIX) && !it.startsWith(CURATED_PLAYLIST) }

private val QueueTrack.isVideo: Boolean
    get() = kind == QueueTrack.KIND_VIDEO || kind == QueueTrack.KIND_UPLOAD
