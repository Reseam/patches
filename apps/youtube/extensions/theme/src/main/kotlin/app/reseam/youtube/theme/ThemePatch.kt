// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("ThemePatch")

package app.reseam.youtube.theme

import android.app.Activity
import android.app.Application
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.ImageView
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.colors.LikeAnimation
import app.reseam.youtube.colors.applyColors
import app.reseam.youtube.colors.areColorsReplaced
import app.reseam.youtube.colors.chosen
import app.reseam.youtube.colors.playerButtonColors
import app.reseam.youtube.colors.recolorFade
import app.reseam.youtube.colors.solid
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.ThemeSettings

private val chosenButtonColor = ThemeSettings.playerButtonColor.chosen

@Export
fun init(application: Application) =
    applyColors(application, Theme.DARK.changedColors(application) + Theme.LIGHT.changedColors(application) + playerButtonColors(application, chosenButtonColor))

@Export
fun mainActivityCreated(activity: Activity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setLaunchScreen(activity)
}

// A player button has the chosen color as its tint, which YouTube then paints over.
@Export
fun getIconColor(icon: ImageView, original: Int): Int =
    chosenButtonColor?.takeIf { areColorsReplaced && icon.imageTintList?.defaultColor == it } ?: original

@Export
fun colorLikeAnimation(view: View, animation: Any) {
    if (areColorsReplaced) Theme.current?.chosenText?.let { LikeAnimation.color(view, animation, it) }
}

@Export fun showsBackgrounds(): Boolean = Theme.DARK.backgroundSetting.showsChoice

@Export fun showsCustomDarkBackground(): Boolean = Theme.DARK.backgroundSetting.showsCustom

@Export fun showsCustomLightBackground(): Boolean = Theme.LIGHT.backgroundSetting.showsCustom

@Export fun getTextColor(original: Int): Int = if (areColorsReplaced) Theme.current?.text(original) ?: original else original

@Export fun getValue(originalValue: Int): Int = themeWithBackground(originalValue)?.background() ?: originalValue

// A theme's buttons have the other theme's background color.
private fun themeWithBackground(color: Int): Theme? =
    Theme.entries.firstOrNull { it.hasBackground(color) }?.takeIf { it == (Theme.current ?: it) }

// Feed cards draw the row under the title as a fade out of the background, or into a tint that is not the theme's.
@Export fun getGradient(colors: IntArray, positions: FloatArray?): IntArray = recolorFade(colors) { themeWithBackground(it)?.background() }

// In light theme the bar above a video asks for a black, which has to stay behind its white icons.
@Export
fun getAmbientColor(original: Int): Int =
    Theme.current?.takeIf { it == Theme.DARK || Color.luminance(original.solid) > 0.5f }?.backgroundAsOpaqueAs(original) ?: original

@Export fun isLightColor(color: Int, original: Boolean): Boolean = if (areColorsReplaced) Color.luminance(color) > 0.5f else original

@Export
fun gradientLoadingScreenEnabled(): Boolean = AppearanceSettings.gradientLoadingScreen.value

@Export
fun showSplashScreen(original: Boolean): Boolean =
    AppearanceSettings.splashScreenAnimationStyle.value != "0" && original

// State 5 falls back to creating the splash when the startup predicate is false.
@Export
fun splashStartupState(original: Int): Int =
    if (original == 5 && AppearanceSettings.splashScreenAnimationStyle.value == "0") 4 else original

@Export
fun getLoadingScreenType(original: Int): Int {
    val replacement =
        AppearanceSettings.splashScreenAnimationStyle.value.takeUnless { it == "0" }?.toIntOrNull()
            ?: return original
    if (replacement != original) Logger.debug { "Loading screen type: $original -> $replacement" }
    return replacement
}
