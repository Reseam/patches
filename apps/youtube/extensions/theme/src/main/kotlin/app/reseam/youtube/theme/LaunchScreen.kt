// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.theme

import android.annotation.TargetApi
import android.app.Activity
import android.os.Build
import app.reseam.bundle.identifier
import app.reseam.youtube.colors.areColorsReplaced
import app.reseam.youtube.settings.ThemeSettings

/** Picks the screen Android shows while it starts the app. Android draws it itself and knows no custom color. */
@TargetApi(Build.VERSION_CODES.S)
internal fun setLaunchScreen(activity: Activity) {
    val name = if (ThemeSettings.materialYou.value) "material_you" else "${Theme.DARK.backgroundSetting.preset}_${Theme.LIGHT.backgroundSetting.preset}"
    val style = if (areColorsReplaced) activity.identifier("reseam_launch_$name", "style") else 0
    activity.splashScreen.setSplashScreenTheme(style)
}
