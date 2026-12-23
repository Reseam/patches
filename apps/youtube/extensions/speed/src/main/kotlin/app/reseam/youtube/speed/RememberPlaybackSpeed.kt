// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("RememberPlaybackSpeed")

package app.reseam.youtube.speed

import app.reseam.bundle.Logger
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.video.VideoInformation

private const val MUSIC_CHECK_MILLISECONDS = 3000L

@Volatile private var newVideoStarted = false

// The started video whose speed waits until YouTube tells whether it is music. Set right after another speed, normal
// speed could reach the player first.
private var waitingVideoId: String? = null

// YouTube keeps a speed for the next video, so the one music interrupted has to be brought back.
private var speedBeforeMusic = 0f

@Export
fun newVideoStarted(controller: VideoInformation.PlaybackController) {
    newVideoStarted = true
}

@Export
fun applyDefaultPlaybackSpeed() {
    if (!newVideoStarted) return
    newVideoStarted = false
    waitingVideoId = null
    if (!VideoSettings.musicVideosAtNormalSpeed.value || VideoInformation.lastVideoIdIsShort) return playAt(defaultSpeed)
    val videoId = VideoInformation.videoId
    waitingVideoId = videoId
    val music = isMusicVideo(videoId)
    if (music != null) return musicKnown(videoId, music)
    mainThreadHandler().postDelayed(
        { if (videoId == waitingVideoId) playAtDefaultSpeed() },
        MUSIC_CHECK_MILLISECONDS,
    )
}

internal fun musicKnown(videoId: String, music: Boolean) {
    if (videoId != waitingVideoId) return
    waitingVideoId = null
    if (music) playAtNormalSpeed() else playAtDefaultSpeed()
}

private fun playAtNormalSpeed() {
    if (speedBeforeMusic == 0f) speedBeforeMusic = VideoInformation.playbackSpeed
    VideoInformation.overridePlaybackSpeed(1f)
    Logger.debug { "Music video at normal speed" }
}

private fun playAtDefaultSpeed() {
    val speed = if (defaultSpeed > 0f) defaultSpeed else speedBeforeMusic
    speedBeforeMusic = 0f
    playAt(speed)
}

private fun playAt(speed: Float) {
    if (speed <= 0f) return
    VideoInformation.overridePlaybackSpeed(speed)
    Logger.debug { "Default playback speed applied: $speed" }
}

val defaultSpeed: Float
    get() =
        VideoSettings.playbackSpeedDefault.value.toFloatOrNull()?.takeIf {
            it > 0 && it <= PLAYBACK_SPEED_MAXIMUM
        } ?: 0f

@Export
fun userSelectedPlaybackSpeed(speed: Float) {
    waitingVideoId = null
    speedBeforeMusic = 0f
    if (!VideoSettings.rememberPlaybackSpeed.value) return
    VideoSettings.playbackSpeedDefault.value = speed.toString()
    Logger.debug { "Remembered playback speed: $speed" }
}
