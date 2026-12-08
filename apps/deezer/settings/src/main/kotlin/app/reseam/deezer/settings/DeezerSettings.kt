// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.deezer.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object PlaybackSettings : SettingsGroup(DeezerStrings) {
    val onDemandPlayback by toggle(default = true, icon = Vector.lucide("list-music"))
}

object DownloadSettings : SettingsGroup(DeezerStrings) {
    val allowDownloads by toggle(default = true, icon = Vector.lucide("download"))
}

object AdSettings : SettingsGroup(DeezerStrings) {
    val blockAds by toggle(default = true, icon = Vector.lucide("megaphone-off"))
}

object PremiumSettings : SettingsGroup(DeezerStrings) {
    val hidePremiumUpsells by toggle(default = true, icon = Vector.lucide("gem"))
}

object RegionSettings : SettingsGroup(DeezerStrings) {
    val routeThroughProxy by toggle(default = true, icon = Vector.lucide("globe"))
    // Stored only, with no settings entry.
    val proxyCredential by text(default = "")
}
