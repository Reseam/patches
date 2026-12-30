// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("SeekbarColor")

package app.reseam.youtube.theme

import android.graphics.Color
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.colors.chosen
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.PlayerControlsSettings
import com.airbnb.lottie.LottieAnimationView

private val originalColor = 0xFFFF0000.toInt()
private const val UNPLAYED_COLOR = 0x33FFFFFF
private val loadedColor = 0xB3FFFFFF.toInt()
private val feedColor = 0xFFFF0033.toInt()
private val feedColors = intArrayOf(feedColor, 0xFFFF2791.toInt())
private val feedPositions = floatArrayOf(0.8f, 1.0f)
private val hiddenGradient = intArrayOf(0, 0)
private val customEnabled = PlayerControlsSettings.seekbarCustomColor.value
private val hideThumbnail = PlayerControlsSettings.hideSeekbarThumbnail.value
private val customGradient =
    if (customEnabled)
        intArrayOf(
            PlayerControlsSettings.seekbarCustomColorPrimary.value,
            PlayerControlsSettings.seekbarCustomColorAccent.chosen ?: PlayerControlsSettings.seekbarCustomColorPrimary.value,
        )
    else intArrayOf(originalColor, 0xFFFF2791.toInt())
private val customColor = customGradient[0]
private val splashColors = SplashColors(customColor, customGradient)

@Export
fun setSplashAnimationLottie(view: LottieAnimationView, resourceId: Int) =
    setSeekbarSplashAnimation(view, resourceId, splashColors.takeIf { customEnabled })
@Export fun hidesThumbnailProgress(): Boolean = hideThumbnail

/** Whether the bar is drawn with the gradient, whose colors can be changed, or with YouTube's red drawable. */
@Export
fun showWatchHistoryProgressDrawable(original: Boolean): Boolean = customEnabled || original

@Export
fun getLithoColor(color: Int): Int =
    when {
        color != originalColor && color != feedColor -> color
        hideThumbnail -> 0
        customEnabled -> customColor
        else -> color
    }

@Export
fun getPlayerLinearGradient(original: IntArray, x0: Int, y1: Int): IntArray =
    when {
        hideThumbnail && x0 == 0 && y1 == 0 -> hiddenGradient
        customEnabled -> customGradient
        else -> original
    }

@Export
fun getLithoLinearGradient(colors: IntArray, positions: FloatArray?): IntArray {
    if (!customEnabled && !hideThumbnail) return colors
    val isFeedGradient = feedColors.contentEquals(colors) && feedPositions.contentEquals(positions)
    return when {
        isFeedGradient -> if (hideThumbnail) hiddenGradient else customGradient
        else -> {
            Logger.debug {
                "Ignoring gradient colors: ${colors.contentToString()} positions: ${positions.contentToString()}"
            }
            colors
        }
    }
}

@Export
fun getVideoPlayerSeekbarClickedColor(color: Int): Int =
    if (customEnabled && color == originalColor) customColor else color

@Export
fun getVideoPlayerSeekbarColor(original: Int): Int =
    if (customEnabled) transformedColor(original, originalColor, customColor) else original

@Export
fun getVideoPlayerUnplayedColor(original: Int): Int =
    if (customEnabled)
        transformedColor(original, UNPLAYED_COLOR, PlayerControlsSettings.seekbarCustomColorUnplayed.value)
    else original

@Export
fun getVideoPlayerLoadedColor(original: Int): Int {
    val chosen = PlayerControlsSettings.seekbarCustomColorLoaded.chosen
    return if (customEnabled && chosen != null) transformedColor(original, loadedColor, chosen)
    else getVideoPlayerUnplayedColor(original)
}

private fun hsv(color: Int): FloatArray = FloatArray(3).also { Color.colorToHSV(color, it) }

/** Moves [original] by the difference between [from] and [to], so shades of [from] become the same shades of [to]. */
private fun transformedColor(original: Int, from: Int, to: Int): Int = runCatching {
    val target = hsv(to)
    val brightness = (target[2] + hsv(original)[2] - hsv(from)[2]).coerceIn(0f, 1f)
    val alpha = (Color.alpha(to) + Color.alpha(original) - Color.alpha(from)).coerceIn(0, 255)
    Color.HSVToColor(alpha, floatArrayOf(target[0], target[1], brightness)).also { replacement ->
        Logger.debug { "Seekbar color: ${original.hexColor()} -> ${replacement.hexColor()}" }
    }
}
    .getOrDefault(original)

private fun Int.hexColor(): String = "#${toUInt().toString(16).uppercase().padStart(8, '0')}"
