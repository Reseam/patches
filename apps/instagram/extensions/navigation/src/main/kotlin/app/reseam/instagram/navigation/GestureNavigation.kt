// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GestureNavigation")

package app.reseam.instagram.navigation

import android.content.Context
import android.provider.Settings
import app.reseam.runtime.Export

private const val NAVIGATION_MODE = "navigation_mode"
private const val GESTURES = 2

// With buttons the space is theirs, and the tabs would end up under them.
@Export
fun isOn(context: Context): Boolean = Settings.Secure.getInt(context.contentResolver, NAVIGATION_MODE, 0) == GESTURES
