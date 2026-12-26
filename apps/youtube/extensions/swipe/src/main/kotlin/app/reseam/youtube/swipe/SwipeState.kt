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
import android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
import app.reseam.bundle.identifier
import app.reseam.youtube.audio.VolumeBoost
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
    private val brightnessIcon by lazy { icon("yt_outline_brightness_vd_theme_24") }
    private val volumeIcon by lazy { icon("yt_outline_volume_on_white_24") }
    private val mutedIcon by lazy { icon("yt_outline_volume_off_white_24") }
    private val gesture = SwipeGesture(this)
    val forwarding
        get() = gesture.forwarding

    private var swipedBrightness: Float? = null
    private val hide = Runnable { overlay.visibility = View.GONE }

    val maxVolume
        get() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    // The level last set, in stream indices; between indices only the app's audio knows it.
    private var setVolume: Pair<Int, Float>? = null

    /** The volume in stream indices, past the maximum with boost. A volume changed elsewhere resets the fine part. */
    val volumeLevel: Float
        get() {
            val index = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            setVolume?.takeIf { it.first == index }?.let { return it.second }
            setVolume = null
            FineVolume.reset()
            return index + VolumeBoost.gain * maxVolume
        }

    /** One step of a volume swipe in stream indices: the stream's own, or the chosen percentage. */
    val volumeStep: Float
        get() = swipeNumber(PlayerControlsSettings.swipeVolumeStep, 0f, 0f, 100f).takeIf { it > 0 }
            ?.let { it / 100 * maxVolume } ?: 1f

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

    fun cancelGesture() = gesture.cancel()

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
        val adjusted = level.snapTo(volumeStep).coerceIn(min.toFloat(), max * (1 + boostLimit))
        val (index, gain) = FineVolume.split(audio, adjusted.coerceAtMost(max.toFloat()), min)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, index, 0)
        FineVolume.set(index, gain)
        VolumeBoost.gain = if (max == 0) 0f else ((adjusted - max) / max).coerceAtLeast(0f)
        setVolume = index to adjusted
        val volume = if (max == 0) 0f else adjusted / max
        show(
            SwipeFeedback(
                YouTubeStrings.swipeOverlayVolume,
                YouTubeStrings.swipeOverlayPercentage((volume * 100).roundToInt()),
                volume / (1 + boostLimit),
                PlayerControlsSettings.swipeOverlayProgressVolumeColor.value,
                if (volume == 0f) mutedIcon else volumeIcon,
            )
        )
    }

    fun setBrightnessLevel(level: Float) {
        val step = swipeNumber(PlayerControlsSettings.swipeBrightnessStep, 1f, .1f, 100f) / 100
        val value = level.snapTo(step).coerceIn(0f, 1f)
        val brightness =
            if (value == 0f && PlayerControlsSettings.swipeLowestValueEnableAutoBrightness.value) BRIGHTNESS_OVERRIDE_NONE
            else value
        setBrightness(brightness)
        swipedBrightness = brightness
        show(
            SwipeFeedback(
                YouTubeStrings.swipeOverlayBrightness,
                if (brightness < 0) YouTubeStrings.swipeOverlayAuto
                else YouTubeStrings.swipeOverlayPercentage((brightness * 100).roundToInt()),
                brightness.coerceAtLeast(0f),
                PlayerControlsSettings.swipeOverlayProgressBrightnessColor.value,
                brightnessIcon,
            )
        )
    }

    private fun icon(name: String) = checkNotNull(activity.getDrawable(activity.identifier(name, "drawable"))).mutate()

    private fun setBrightness(value: Float) {
        val attributes = activity.window.attributes
        if (attributes.screenBrightness == value) return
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
        if (PlayerControlsSettings.swipeBrightness.value) updateBrightness(fullscreen)
    }

    private fun updateBrightness(fullscreen: Boolean) {
        val remember = PlayerControlsSettings.swipeRememberBrightness.value
        if (remember) swipedBrightness?.let { PlayerControlsSettings.swipeRememberedBrightness.value = it.toString() }
        swipedBrightness = null
        setBrightness(
            if (fullscreen && remember)
                swipeNumber(PlayerControlsSettings.swipeRememberedBrightness, BRIGHTNESS_OVERRIDE_NONE, BRIGHTNESS_OVERRIDE_NONE, 1f)
            else BRIGHTNESS_OVERRIDE_NONE
        )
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

private fun Float.snapTo(step: Float): Float = (this / step).roundToInt() * step
