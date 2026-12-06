// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("OpenVideosFullscreen")

package app.reseam.youtube.playerui

import android.content.pm.ActivityInfo
import android.view.View
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.PlayerSettings

private val orientationThread = mainThreadHandler()

// The orientation the activity asked for before a landscape video was turned, restored when fullscreen ends.
private var previousOrientation: Int? = null

@Export
fun followPlayerType() {
    PlayerType.onChange.add { type -> if (type != PlayerType.WATCH_WHILE_FULLSCREEN) orientationThread.post(::restoreOrientation) }
}

// Videos opened fullscreen start in YouTube's portrait fullscreen; a landscape video turns the screen as the
// fullscreen button does.
@Export
fun videoLaidOut(video: View) {
    if (!PlayerSettings.openVideosFullscreen.value || previousOrientation != null) return
    if (PlayerType.current != PlayerType.WATCH_WHILE_FULLSCREEN || video.width <= video.height) return
    val activity = YouTubeContext.mainActivity ?: return
    if (activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) return
    previousOrientation = activity.requestedOrientation
    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
}

private fun restoreOrientation() {
    val previous = previousOrientation ?: return
    previousOrientation = null
    val activity = YouTubeContext.mainActivity ?: return
    if (activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) activity.requestedOrientation = previous
}
