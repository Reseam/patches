// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MiniplayerStyle")

package app.reseam.youtube.miniplayer

import app.reseam.runtime.Export
import app.reseam.youtube.settings.PlayerSettings

// The compact miniplayer makes its bar out of the one with its buttons on the video. A part below the video would not fit in it.
private val chosen: Int?
    get() =
        when (if (PlayerSettings.compactMiniplayer.value) "PLAY_ON_VIDEO" else PlayerSettings.miniplayerStyle.value) {
            "EXPAND_ON_VIDEO" -> 1
            "TITLE_BELOW" -> 2
            "SEEK_BUTTONS_BELOW" -> 3
            "PLAY_ON_VIDEO" -> 4
            "BAR" -> 5
            else -> null
        }

@Export fun style(original: Int): Int = chosen ?: original

@Export fun floats(original: Boolean): Boolean = original || chosen != null
