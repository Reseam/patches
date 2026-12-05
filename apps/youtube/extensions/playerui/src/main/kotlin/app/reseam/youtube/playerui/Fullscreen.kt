// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Fullscreen")

package app.reseam.youtube.playerui

import android.view.View
import app.reseam.bundle.identifier
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.player.VideoState
import app.reseam.youtube.settings.PlayerSettings
import java.lang.ref.WeakReference

private const val DEFAULT_ZOOM_PERCENT = 125f

private val main = mainThreadHandler()

// The player can switch to fullscreen without laying the video out again.
private var videoView = WeakReference<View>(null)

@Export
fun initialize() {
    VideoState.onChange.add(::exitAtEnd)
    PlayerType.onChange.add { main.post { videoView.get()?.let(::layoutVideo) } }
}

private fun exitAtEnd(state: VideoState) {
    if (state != VideoState.ENDED || PlayerType.current != PlayerType.WATCH_WHILE_FULLSCREEN) return
    if (!PlayerSettings.exitFullscreenAtEnd.value) return
    val activity = YouTubeContext.mainActivity ?: return
    activity.findViewById<View>(activity.identifier("fullscreen_button", "id"))?.performClick()
}

@Export
fun layoutVideo(video: View) {
    videoView = WeakReference(video)
    val parent = video.parent as? View ?: return
    if (video.width == 0 || video.height == 0) return
    val fullscreen = PlayerType.current == PlayerType.WATCH_WHILE_FULLSCREEN
    val (scaleX, scaleY) = if (fullscreen) fullscreenScale(video, parent) else 1f to 1f
    video.scaleX = scaleX
    video.scaleY = scaleY
    video.translationY = if (fullscreen) fullscreenOffset(video, parent) else 0f
}

private fun fullscreenScale(video: View, parent: View): Pair<Float, Float> {
    val widthScale = parent.width / video.width.toFloat()
    val heightScale = parent.height / video.height.toFloat()
    return when (PlayerSettings.fullscreenVideoSize.value) {
        "FILL" -> maxOf(widthScale, heightScale).let { it to it }
        "STRETCH" -> widthScale to heightScale
        "ZOOM" -> {
            val percent = PlayerSettings.fullscreenVideoZoom.value.toFloatOrNull() ?: DEFAULT_ZOOM_PERCENT
            (percent.coerceIn(100f, 400f) / 100).let { it to it }
        }
        else -> 1f to 1f
    }
}

private fun fullscreenOffset(video: View, parent: View): Float {
    val top = video.top + video.height * (1 - video.scaleY) / 2
    return when (PlayerSettings.fullscreenVideoPosition.value) {
        "TOP" -> -top
        "BOTTOM" -> parent.height - top - video.height * video.scaleY
        else -> 0f
    }
}
