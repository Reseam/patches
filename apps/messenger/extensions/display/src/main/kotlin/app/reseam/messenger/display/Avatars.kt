// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Avatars")

package app.reseam.messenger.display

import android.content.res.Resources
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.runtime.Export

private const val ROUNDED_CORNER_DP = 8f

@Export
fun cornerRadius(): Float = if (ThemeSettings.roundAvatarCorners.value) ROUNDED_CORNER_DP * Resources.getSystem().displayMetrics.density else 0f

/** The story ring's stroke in pixels: Messenger's own, or the chosen width in dp (0 hides the ring). */
@Export
fun storyRingWidth(width: Float): Float =
    ThemeSettings.storyRingWidth.value.toFloatOrNull()?.let { it * Resources.getSystem().displayMetrics.density } ?: width
