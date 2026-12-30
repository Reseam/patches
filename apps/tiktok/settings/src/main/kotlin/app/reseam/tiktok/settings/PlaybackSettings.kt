// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object PlaybackSettings : SettingsGroup(TikTokStrings) {
    val disableHdr by toggle(default = false, icon = Vector.lucide("zap-off"))
    val disableLooping by toggle(default = false, icon = Vector.lucide("repeat-2"))
    val disableQuic by toggle(default = false, icon = Vector.lucide("cloud-off"))
    val keepClearDisplay by toggle(default = false, icon = Vector.lucide("fullscreen"))
    val keepRefreshRate by toggle(default = false, icon = Vector.lucide("monitor-up"))
    val keepVideoPaused by toggle(default = true, icon = Vector.lucide("circle-pause"))
    // Each value is the shorter side of TikTok's own quality tier; its 540p videos are 576 pixels
    // wide.
    val maximumQuality by
        choice(
            default = "auto",
            choices =
                listOf(
                    Choice("auto", TikTokStrings.maximumQualityAuto),
                    Choice("1080", Verbatim("1080p")),
                    Choice("720", Verbatim("720p")),
                    Choice("576", Verbatim("540p")),
                    Choice("480", Verbatim("480p")),
                ),
            icon = Vector.lucide("tv-minimal-play"),
        )
}
