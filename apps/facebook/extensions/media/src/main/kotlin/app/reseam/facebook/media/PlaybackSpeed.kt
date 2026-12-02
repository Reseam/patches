// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlaybackSpeed")

package app.reseam.facebook.media

import android.content.Context
import android.content.SharedPreferences
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.runtime.Export

private const val NORMAL = 1f
private const val KEY = "speed"

private var preferences: SharedPreferences? = null
private var remembered = NORMAL
private var picking = false

@Export
fun init(context: Context) {
    preferences = context.getSharedPreferences("reseam_playback_speed", Context.MODE_PRIVATE).also {
        remembered = it.getFloat(KEY, NORMAL)
    }
}

// The next speed set comes from the speed menu.
@Export
fun picking() {
    picking = true
}

@Export
fun speed(speed: Float): Float {
    if (!PlaybackSettings.rememberSpeed.value || holding) return speed
    if (!picking) return if (remembered != NORMAL) remembered else speed
    picking = false
    remembered = speed
    preferences?.edit()?.putFloat(KEY, speed)?.apply()
    return speed
}

@Export
fun reapplies(): Boolean = PlaybackSettings.rememberSpeed.value && remembered != NORMAL

@Export
fun remembered(): Float = remembered
