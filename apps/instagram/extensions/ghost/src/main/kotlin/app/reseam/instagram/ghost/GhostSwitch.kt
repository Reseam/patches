// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.ghost

import android.content.Context
import android.widget.Toast
import app.reseam.bundle.showToast
import app.reseam.instagram.settings.GhostSettings
import app.reseam.instagram.settings.InstagramStrings

private val options =
    with(GhostSettings) { listOf(hideTyping, hideDmSeen, hideStorySeen, hideLiveSeen, hideScreenshotNotifications) }

fun switchGhostMode(context: Context) {
    val on = options.filter { it.value }
    val message =
        if (on.isNotEmpty()) {
            GhostSettings.pausedOptions.value = on.joinToString(",") { it.key }
            on.forEach { it.value = false }
            InstagramStrings.ghostModeOff
        } else {
            val paused = GhostSettings.pausedOptions.value.split(",")
            val restored = options.filter { it.key in paused }.onEach { it.value = true }
            if (restored.isEmpty()) InstagramStrings.ghostModeUnused else InstagramStrings.ghostModeOn
        }
    context.showToast(message, Toast.LENGTH_SHORT)
}
