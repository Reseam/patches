// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object DownloadSettings : SettingsGroup(TikTokStrings) {
    val removeWatermark by toggle(default = true, icon = Vector.lucide("droplet-off"))
    val downloadAnyPost by toggle(default = true, icon = Vector.lucide("download"))
    val moreOfflineVideos by toggle(default = true, icon = Vector.lucide("hard-drive-download"))
}
