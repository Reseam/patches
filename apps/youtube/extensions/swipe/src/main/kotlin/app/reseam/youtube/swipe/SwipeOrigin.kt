// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.view.MotionEvent
import android.view.View
import app.reseam.bundle.Logger
import app.reseam.bundle.identifier
import app.reseam.youtube.controls.PlayerControls
import app.reseam.youtube.core.debug
import app.reseam.youtube.player.EngagementPanel
import app.reseam.youtube.player.LockMode
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.video.VideoInformation

internal data class SwipeOrigin(
    val x: Float,
    val y: Float,
    val time: Long,
    val playerType: PlayerType,
    val vertical: SwipeAdjustment?,
    val horizontal: SwipeAdjustment?,
)

internal fun captureSwipeOrigin(owner: SwipeState, event: MotionEvent, density: Float): SwipeOrigin? {
    val type = PlayerType.current
    // Engagement sheets retain ownership even after controls fade and with press-to-engage enabled.
    val eligible =
        event.pointerCount == 1 &&
            !EngagementPanel.isShowing &&
            !LockMode.isLocked &&
            (PlayerControlsSettings.swipePressToEngage.value || !PlayerControls.isVisible)
    Logger.debug { "Swipe gesture: $type, eligible=$eligible, controls=${PlayerControls.isVisible}" }
    if (!eligible) return null
    return when (type) {
        PlayerType.WATCH_WHILE_FULLSCREEN -> fullscreenOrigin(owner, event, density)
        PlayerType.WATCH_WHILE_MAXIMIZED -> playerOrigin(owner, event, density)
        else -> null
    }
}

private fun fullscreenOrigin(owner: SwipeState, event: MotionEvent, density: Float): SwipeOrigin? {
    val decor = owner.activity.window.decorView
    val width = decor.width.toFloat()
    val inside =
        event.x > 20 * density &&
            event.x < width - 20 * density &&
            event.y > 40 * density &&
            event.y < decor.height - 80 * density
    // The panel of more videos closes with a swipe of its own.
    val moreVideos = decor.findViewById<View>(owner.activity.identifier("fullscreen_engagement_overlay", "id"))
    if (!inside || moreVideos?.isShown == true) return null
    val onSide = event.x < width * .375f || event.x > width * .625f
    val onVolumeSide = (event.x > width / 2) != PlayerControlsSettings.swipeSwapSides.value
    val vertical =
        when {
            onSide && onVolumeSide ->
                if (PlayerControlsSettings.swipeVolume.value) SwipeAdjustment.Volume(owner.volumeLevel) else null
            onSide ->
                if (PlayerControlsSettings.swipeBrightness.value) SwipeAdjustment.Brightness(owner.brightness)
                else null
            PlayerControlsSettings.swipeSpeed.value -> SwipeAdjustment.Speed(VideoInformation.playbackSpeed)
            else -> null
        }
    val horizontal =
        when {
            PlayerControlsSettings.swipeSeek.value -> SwipeAdjustment.Seek(VideoInformation.videoTime)
            PlayerControlsSettings.swipeNextPrevious.value -> SwipeAdjustment.Skip
            else -> null
        }
    if (vertical == null && horizontal == null) return null
    return SwipeOrigin(event.x, event.y, event.eventTime, PlayerType.WATCH_WHILE_FULLSCREEN, vertical, horizontal)
}

// The seekbar runs along the bottom of the player and keeps its own sideways drags.
private fun playerOrigin(owner: SwipeState, event: MotionEvent, density: Float): SwipeOrigin? {
    if (!PlayerControlsSettings.swipeNextPrevious.value) return null
    val activity = owner.activity
    val player = activity.findViewById<View>(activity.identifier("watch_player", "id")) ?: return null
    val location = IntArray(2).also(player::getLocationInWindow)
    val inside =
        event.x >= location[0] &&
            event.x < location[0] + player.width &&
            event.y >= location[1] &&
            event.y < location[1] + player.height - 48 * density
    if (!inside) return null
    return SwipeOrigin(event.x, event.y, event.eventTime, PlayerType.WATCH_WHILE_MAXIMIZED, null, SwipeAdjustment.Skip)
}
