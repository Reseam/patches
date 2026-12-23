// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MusicVideos")

package app.reseam.youtube.speed

import app.reseam.bundle.Logger
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.contains
import app.reseam.youtube.core.debug
import java.util.concurrent.ConcurrentHashMap

// "Listen on YouTube Music" in the player menu, which YouTube only offers for music.
private val listenOnYouTubeMusic = "menu_item_listen_in_yt_music".encodeToByteArray()
private val musicVideos = ConcurrentHashMap<String, Boolean>()

/** Null while YouTube has not told yet. */
internal fun isMusicVideo(videoId: String): Boolean? = musicVideos[videoId]

@Export
fun videoOpened(videoId: String?, playerOverlay: ByteArray) {
    if (videoId.isNullOrEmpty()) return
    val music = playerOverlay.contains(listenOnYouTubeMusic)
    Logger.debug { "Music video $videoId: $music" }
    musicVideos[videoId] = music
    postToMainThread { musicKnown(videoId, music) }
}
