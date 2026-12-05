// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RefreshRate")

package app.reseam.youtube.misc

import android.app.Activity
import app.reseam.runtime.Export
import app.reseam.youtube.settings.AppearanceSettings
import kotlin.math.abs

@Export
fun apply(activity: Activity) {
    val rate = AppearanceSettings.refreshRate.value.toFloatOrNull() ?: return
    @Suppress("DEPRECATION") val display = activity.windowManager.defaultDisplay
    val current = display.mode
    val mode =
        display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .minBy { abs(it.refreshRate - rate) }
    activity.window.attributes = activity.window.attributes.apply { preferredDisplayModeId = mode.modeId }
}
