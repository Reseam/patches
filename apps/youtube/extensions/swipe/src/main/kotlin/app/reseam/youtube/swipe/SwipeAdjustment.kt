// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.graphics.Color
import android.text.format.DateUtils
import android.view.KeyEvent
import app.reseam.youtube.core.pressMediaKey
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.video.VideoInformation
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SPEED_MINIMUM = .25f
private const val SPEED_MAXIMUM = 4f
private const val SPEED_RANGE = 2f
private const val SPEED_STEPS_PER_UNIT = 20
private const val SEEK_RANGE_MILLIS = 90_000f

internal sealed class SwipeAdjustment(val horizontal: Boolean) {
    /** Follows the finger, [distance] pixels up or right of where the adjustment began. */
    abstract fun adjust(state: SwipeState, distance: Float)

    open fun finish(state: SwipeState, distance: Float) = Unit

    class Volume(private val start: Float) : SwipeAdjustment(horizontal = false) {
        override fun adjust(state: SwipeState, distance: Float) {
            val sensitivity = swipeNumber(PlayerControlsSettings.swipeVolumeSensitivity, 1f, .1f, 10f)
            state.setVolumeLevel(start + state.verticalFraction(distance) * state.maxVolume * sensitivity)
        }
    }

    class Brightness(private val start: Float) : SwipeAdjustment(horizontal = false) {
        override fun adjust(state: SwipeState, distance: Float) =
            state.setBrightnessLevel(start + state.verticalFraction(distance))
    }

    class Speed(private val start: Float) : SwipeAdjustment(horizontal = false) {
        override fun adjust(state: SwipeState, distance: Float) {
            val raw = start + state.verticalFraction(distance) * SPEED_RANGE
            val speed = ((raw * SPEED_STEPS_PER_UNIT).roundToInt().toFloat() / SPEED_STEPS_PER_UNIT).coerceIn(SPEED_MINIMUM, SPEED_MAXIMUM)
            VideoInformation.overridePlaybackSpeed(speed)
            state.show(
                SwipeFeedback(
                    YouTubeStrings.swipeOverlaySpeed,
                    YouTubeStrings.swipeOverlaySpeedValue(speed.toString()),
                    (speed - SPEED_MINIMUM) / (SPEED_MAXIMUM - SPEED_MINIMUM),
                    Color.WHITE,
                )
            )
        }
    }

    class Seek(private val start: Long) : SwipeAdjustment(horizontal = true) {
        override fun adjust(state: SwipeState, distance: Float) {
            val target = target(state, distance)
            val offset = (target - start) / 1000
            state.show(
                SwipeFeedback(
                    DateUtils.formatElapsedTime(target / 1000),
                    (if (offset < 0) "-" else "+") + DateUtils.formatElapsedTime(abs(offset)),
                    target.toFloat() / VideoInformation.videoLength.coerceAtLeast(1),
                    Color.WHITE,
                )
            )
        }

        override fun finish(state: SwipeState, distance: Float) {
            VideoInformation.seekTo(target(state, distance))
        }

        private fun target(state: SwipeState, distance: Float): Long {
            val offset = (state.horizontalFraction(distance) * SEEK_RANGE_MILLIS).toLong()
            return (start + offset).coerceIn(0, VideoInformation.videoLength.coerceAtLeast(0))
        }
    }

    /** Left plays the next video, right the previous one. */
    data object Skip : SwipeAdjustment(horizontal = true) {
        override fun adjust(state: SwipeState, distance: Float) = Unit

        // The player's next and previous buttons are not views; the media session takes the same keys.
        override fun finish(state: SwipeState, distance: Float) =
            state.audio.pressMediaKey(if (distance < 0) KeyEvent.KEYCODE_MEDIA_NEXT else KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }
}
