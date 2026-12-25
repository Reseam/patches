// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("ThemePatch")

package app.reseam.youtube.theme

import app.reseam.bundle.Logger
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.AppearanceSettings

private enum class ThemeColor(val resourceName: String, vararg val originals: Int) {
    DARK(
        "reseam_theme_dark_background",
        0xFF282828.toInt(),
        0xFF212121.toInt(),
        0xFF181818.toInt(),
        0xFF0F0F0F.toInt(),
        0xFA212121.toInt(),
    ),
    LIGHT("reseam_theme_light_background", 0xFFFFFFFF.toInt(), 0xFFF9F9F9.toInt(), 0xFAFFFFFF.toInt());

    @Volatile private var resourceId = 0

    fun resolve(fallback: Int): Int =
        try {
            val context = YouTubeContext.applicationContext
            val id =
                resourceId.takeIf { it != 0 }
                    ?: context.identifier(resourceName, "color").also { resourceId = it }
            if (id == 0) fallback else context.resources.getColor(id)
        } catch (_: Throwable) {
            fallback
        }
}

@Export
fun getValue(originalValue: Int): Int =
    ThemeColor.entries.firstOrNull { originalValue in it.originals }?.resolve(originalValue)
        ?: originalValue

private const val ALPHA = 0xFF000000.toInt()

// Feed cards draw the row under the title as a surface that fades, out of the background or into a tint. A stop of
// the background takes the theme's color and keeps its opacity, so the fade still starts where the card around it is.
@Export
fun getGradient(colors: IntArray, positions: FloatArray?): IntArray {
    if (colors.none { it and ALPHA == ALPHA }) return colors
    val themed = IntArray(colors.size) { index ->
        val color = colors[index]
        ThemeColor.entries.firstOrNull { color or ALPHA in it.originals }?.let { it.resolve(color) and ALPHA.inv() or (color and ALPHA) } ?: color
    }
    return if (themed.contentEquals(colors)) colors else themed
}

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
