// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AiSongs")

package app.reseam.youtubemusic.queue

import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.core.InnerTube
import app.reseam.youtube.core.debug
import app.reseam.youtube.playback.PlayingVideo
import java.util.concurrent.Executors

private const val REMEMBERED_SONGS = 500
private const val LOOKUPS_AT_ONCE = 4

// State is only touched on the main thread.
private val main = mainThreadHandler()
private val lookups = Executors.newFixedThreadPool(LOOKUPS_AT_ONCE)
// Songs a mix added, with whether YouTube labels them as made with AI, null until it answered.
private val songs = LruCache<String, Verdict>(REMEMBERED_SONGS)
private var playing: String? = null

private class Verdict(var isAi: Boolean? = null)

@Export
fun initialize() = PlayingVideo.observe {
    if (PlayingVideo.videoId != playing) {
        playing = PlayingVideo.videoId
        skipIfAi(PlayingVideo.videoId)
    }
}

@Export
fun onQueue(response: ByteArray) {
    if (!isMix(response)) return
    val ids = WatchQueue.upcoming(response).mapNotNull { it.videoId }
    main.post { ids.filter { songs.get(it) == null }.forEach(::lookUp) }
}

private fun lookUp(videoId: String) {
    songs.put(videoId, Verdict())
    lookups.execute {
        val isAi = InnerTube.isMadeWithAi(videoId)
        main.post {
            songs.get(videoId)?.isAi = isAi
            if (videoId == playing) skipIfAi(videoId)
        }
    }
}

private fun skipIfAi(videoId: String) {
    if (songs.get(videoId)?.isAi != true) return
    Logger.debug { "Skipping $videoId, made with AI" }
    PlayingVideo.skipToNext()
}
