// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import app.reseam.bundle.color
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings
import kotlin.math.roundToInt

internal class SwipeState(val activity: Activity) {
    private val audioManager = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager?
    val audio
        get() = checkNotNull(audioManager) { "The activity must provide an audio service" }

    val overlay =
        SwipeOverlay(activity).apply {
            visibility = View.GONE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            isClickable = false
        }
    private val gesture = SwipeGesture(this)
    val forwarding
        get() = gesture.forwarding

    private data class BrightnessOverride(val original: Float, val saved: Float = -1f)

    private var brightnessOverride: BrightnessOverride? = null
    private val hide = Runnable { overlay.visibility = View.GONE }

    val maxVolume
        get() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    val volumeLevel: Float
        get() = audio.getStreamVolume(AudioManager.STREAM_MUSIC) + VolumeBoost.gain * maxVolume

    val brightness: Float
        get() {
            val screenBrightness = activity.window.attributes.screenBrightness
            if (screenBrightness >= 0) return screenBrightness
            return android.provider.Settings.System.getInt(
                activity.contentResolver,
                android.provider.Settings.System.SCREEN_BRIGHTNESS,
                128,
            ) / 255f
        }

    fun touch(event: MotionEvent): Boolean = gesture.touch(event)

    fun abortGesture() = gesture.abort()

    fun verticalFraction(distance: Float): Float = distance / (activity.window.decorView.height * .6f).coerceAtLeast(1f)

    fun horizontalFraction(distance: Float): Float = distance / activity.window.decorView.width.coerceAtLeast(1)

    fun pressMediaKey(key: Int) =
        listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { audio.dispatchMediaKeyEvent(KeyEvent(it, key)) }

    /** Steps past the stream's maximum raise the boost instead, up to its limit. */
    fun setVolumeLevel(level: Float) {
        val max = maxVolume
        val min =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                audio.getStreamMinVolume(AudioManager.STREAM_MUSIC)
            else 0
        val boostLimit = swipeNumber(PlayerControlsSettings.swipeVolumeBoost, 0f, 0f, 300f) / 100
        val adjusted = level.coerceIn(min.toFloat(), max * (1 + boostLimit))
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, adjusted.roundToInt().coerceAtMost(max), 0)
        VolumeBoost.gain = if (max == 0) 0f else ((adjusted - max) / max).coerceAtLeast(0f)
        val volume = if (max == 0) 0f else adjusted / max
        show(
            SwipeFeedback(
                YouTubeStrings.swipeOverlayVolume,
                YouTubeStrings.swipeOverlayPercentage((volume * 100).roundToInt()),
                volume / (1 + boostLimit),
                PlayerControlsSettings.swipeOverlayProgressVolumeColor.color,
            )
        )
    }

    fun setBrightnessLevel(level: Float) {
        val previous = brightnessOverride ?: BrightnessOverride(activity.window.attributes.screenBrightness)
        brightnessOverride = previous
        val value = level.coerceIn(0f, 1f)
        val brightness =
            if (value == 0f && PlayerControlsSettings.swipeLowestValueEnableAutoBrightness.value) -1f
            else value
        setBrightness(brightness)
        brightnessOverride = previous.copy(saved = brightness)
        show(
            SwipeFeedback(
                YouTubeStrings.swipeOverlayBrightness,
                if (brightness < 0) YouTubeStrings.swipeOverlayAuto
                else YouTubeStrings.swipeOverlayPercentage((brightness * 100).roundToInt()),
                brightness.coerceAtLeast(0f),
                PlayerControlsSettings.swipeOverlayProgressBrightnessColor.color,
            )
        )
    }

    private fun setBrightness(value: Float) {
        val attributes = activity.window.attributes
        attributes.screenBrightness = value
        activity.window.attributes = attributes
    }

    fun playerChanged(type: PlayerType) {
        val fullscreen = type == PlayerType.WATCH_WHILE_FULLSCREEN
        if (!fullscreen) {
            gesture.cancel()
            swipeMain.removeCallbacks(hide)
            hide.run()
        }
        val brightness = brightnessOverride
        if (brightness != null && PlayerControlsSettings.swipeSaveAndRestoreBrightness.value) {
            setBrightness(if (fullscreen) brightness.saved else brightness.original)
        }
    }

    fun show(feedback: SwipeFeedback) {
        overlay.feedback = feedback
        overlay.visibility = View.VISIBLE
        overlay.bringToFront()
        overlay.invalidate()
        swipeMain.removeCallbacks(hide)
        swipeMain.postDelayed(
            hide,
            swipeNumber(PlayerControlsSettings.swipeOverlayTimeout, 1000f, 100f, 10000f).toLong(),
        )
    }
}
