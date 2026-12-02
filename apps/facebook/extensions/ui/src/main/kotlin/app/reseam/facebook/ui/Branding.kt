// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Branding")

package app.reseam.facebook.ui

import android.app.Activity
import app.reseam.bundle.selectLauncherAlias
import app.reseam.facebook.settings.ThemeSettings
import app.reseam.runtime.Export

// Facebook's launcher entry and its own icon aliases keep their original names in every package.
private const val LAUNCHER = "com.facebook.katana.LoginActivity"

@Export
fun applyIcon(activity: Activity) {
    val icon = ThemeSettings.appIcon.value
    activity.selectLauncherAlias(LAUNCHER, if (icon == "default") LAUNCHER else "$LAUNCHER.$icon")
}
