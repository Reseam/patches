// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentSheet")

package app.reseam.facebook.comments

import app.reseam.facebook.settings.CommentSettings
import app.reseam.runtime.Export

// The share of the screen the sheet opens at; 1 or more fills it.
@Export
fun height(height: Float): Float = when (CommentSettings.sheetHeight.value) {
    "full" -> 1f
    "half" -> 0.5f
    else -> height
}
