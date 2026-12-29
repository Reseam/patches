// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.threads.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.toggle

object AdSettings : SettingsGroup(ThreadsStrings) {
    val hideAds by toggle(default = true, icon = Vector.lucide("megaphone-off"))
}

object PlaybackSettings : SettingsGroup(ThreadsStrings) {
    val disableVideoAutoplay by toggle(default = false, icon = Vector.lucide("circle-pause"))
}

object DownloadSettings : SettingsGroup(ThreadsStrings) {
    val saveVideos by toggle(default = false, icon = Vector.lucide("download"))
    val downloadFolder by folder(default = "Threads", icon = Vector.lucide("folder-open"), takesEffect = TakesEffect.IMMEDIATELY)
}

object LinkSettings : SettingsGroup(ThreadsStrings) {
    val openLinksExternally by toggle(default = false, icon = Vector.lucide("external-link"))
}
