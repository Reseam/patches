// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThemeColors")

package app.reseam.messenger.display

import android.graphics.Color
import android.os.Build
import app.reseam.bundle.color
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.runtime.Export

private const val DARKEST = 0.08f

/** Messenger's [color] for a theme token, in the chosen palette: its blues take the accent, dark greys the surface. */
@Export
fun themed(color: Int, dark: Boolean): Int {
    if (!attached) return color
    val hsv = FloatArray(3).also { Color.colorToHSV(color, it) }
    val themed = when {
        isMessengerBlue(hsv) && (dark || ThemeSettings.lightModeAccent.value) -> accent(dark)
        dark && hsv[1] < 0.1f && hsv[2] < 0.2f -> surface(hsv[2])
        !dark && ThemeSettings.lightModeGrays.value && hsv[1] < 0.1f && hsv[2] in 0.85f..0.99f -> lightSurface(hsv[2])
        else -> null
    }
    return themed?.let { Color.argb(Color.alpha(color), Color.red(it), Color.green(it), Color.blue(it)) } ?: color
}

private fun isMessengerBlue(hsv: FloatArray) = hsv[0] in 195f..235f && hsv[1] > 0.45f && hsv[2] > 0.5f

private val materialYou get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private fun accent(dark: Boolean): Int? = when (ThemeSettings.accentColor.value) {
    "material_you" -> if (materialYou) wallpaperAccent(dark) else null
    "custom" -> ThemeSettings.customAccentColor.color
    else -> null
}

private fun wallpaperAccent(dark: Boolean): Int {
    val style = ThemeSettings.paletteStyle.value
    val base = app.getColor(
        when {
            style == "expressive" -> if (dark) android.R.color.system_accent3_200 else android.R.color.system_accent3_600
            dark -> android.R.color.system_accent1_200
            else -> android.R.color.system_accent1_600
        },
    )
    val hsv = FloatArray(3).also { Color.colorToHSV(base, it) }
    when (style) {
        "vibrant" -> hsv[1] = (hsv[1] * 1.3f).coerceAtMost(1f)
        "rainbow" -> hsv[1] = (hsv[1] * 1.6f).coerceAtMost(1f)
        "fruit_salad" -> hsv[0] = (hsv[0] + 310f) % 360f
        "neutral" -> hsv[1] *= 0.4f
        "monochrome" -> hsv[1] = 0f
    }
    return Color.HSVToColor(hsv)
}

// Keeps Messenger's steps between surfaces: the darkest stays darkest.
private fun surface(value: Float): Int? = when (ThemeSettings.darkBackground.value) {
    "black" -> if (value < DARKEST) Color.BLACK else null
    "custom" -> ThemeSettings.customDarkBackground.color.let { if (value < DARKEST) it else lighter(it) }
    "material_you" -> if (materialYou) app.getColor(if (value < DARKEST) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_800) else null
    else -> null
}

// Light grays take the wallpaper's neutral tint, keeping their lightness steps.
private fun lightSurface(value: Float): Int? =
    if (materialYou) app.getColor(if (value > 0.95f) android.R.color.system_neutral1_10 else android.R.color.system_neutral1_100) else null

private fun lighter(color: Int): Int {
    val hsv = FloatArray(3).also { Color.colorToHSV(color, it) }
    hsv[2] = (hsv[2] + 0.08f).coerceAtMost(1f)
    return Color.HSVToColor(hsv)
}
