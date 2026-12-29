// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("XTheme")

package app.reseam.x.theme

import android.app.Activity
import android.app.Application
import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import app.reseam.bundle.selectLauncherAlias
import app.reseam.runtime.Export
import app.reseam.x.settings.AppearanceSettings

private const val RGB_MASK = 0xffffff

private lateinit var app: Application

@Export
fun init(application: Application) {
    app = application
}

@Export external fun twitterResource(id: Int): Int

@Export external fun twitterSplashTheme(): Int

@Export external fun twitterBlue(): Int

/** Whether settings can be read: providers start before the application does. */
internal val started get() = ::app.isInitialized

@Export fun twitter(): Boolean = AppearanceSettings.twitterBranding.value

@Export fun branded(id: Int): Int = if (twitter()) twitterResource(id) else id

@Export
fun applyLauncherBranding(activity: Activity?) {
    activity ?: return
    val prefix = "${activity.packageName}.reseam_"
    activity.selectLauncherAlias(prefix, prefix + if (twitter()) "twitter" else "x")
}

// The splash screen theme applies from the next launch.
@Export
fun applySplashBranding(activity: Activity?) {
    activity ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        activity.splashScreen.setSplashScreenTheme(if (twitter()) twitterSplashTheme() else Resources.ID_NULL)
    }
}

@Export external fun brandColor(composer: Any?): Long

// Lights out colors and their Dim shades, mostly from X's own Dim palette (its last release was 12.46).
private val dimShades =
    mapOf(
        0x030303 to 0x15202b,
        0x051d2b to 0x163043,
        0x121314 to 0x101922,
        0x141414 to 0x1e2732,
        0x15181c to 0x182430,
        0x242424 to 0x15202b,
        0x262626 to 0x2c3640,
        0x2f3336 to 0x38444d,
        0x37434d to 0x38444d,
        0x4d4d4d to 0x3d5466,
        0x7c838a to 0x8899a6,
        0xd9d9d9 to 0xffffff,
    )

@Export
fun dimmed(color: Long): Long {
    if (AppearanceSettings.darkTheme.value != "dim") return color
    val argb = (color ushr 32).toInt()
    val shade = dimShades[argb and RGB_MASK] ?: return color
    return composeColor(argb and RGB_MASK.inv() or shade)
}

@Export fun isDark(color: Long): Boolean = Color.luminance((color ushr 32).toInt()) < 0.5f

@Export fun overridesAccent(): Boolean = accentArgb() != null

@Export fun accent(): Long = composeColor(accentArgb() ?: 0)

private fun composeColor(argb: Int): Long = argb.toLong().and(0xffffffffL) shl 32

private fun accentArgb(): Int? =
    pickedAccent() ?: twitterBlue().takeIf { twitter() }

private fun pickedAccent(): Int? =
    when (AppearanceSettings.accentColor.value) {
        // The wallpaper palette is an overlay on the app's resources; Resources.getSystem() keeps the stock palette.
        "material_you" ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) app.getColor(android.R.color.system_accent1_400) else null
        "custom" -> AppearanceSettings.customAccentColor.value
        else -> null
    }
