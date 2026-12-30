// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.toggle

object DownloadSettings : SettingsGroup(FacebookStrings) {
    val filesToDownloads by toggle(default = true, icon = Vector.lucide("folder-down"), takesEffect = TakesEffect.IMMEDIATELY)
    val saveAnyStory by toggle(default = true, icon = Vector.lucide("download"), takesEffect = TakesEffect.IMMEDIATELY)
    val downloadVideos by toggle(default = false, icon = Vector.lucide("video"))
    val downloadFolder by folder(default = "Facebook", icon = Vector.lucide("folder-open"), takesEffect = TakesEffect.IMMEDIATELY)
}
