// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object InboxSettings : SettingsGroup(TikTokStrings) {
    val hideInboxStories by toggle(default = false, icon = Vector.lucide("circle-dot"))
    val hideInboxSuggestions by toggle(default = true, icon = Vector.lucide("user-plus"))
    val hideInboxBanners by toggle(default = false, icon = Vector.lucide("bell-off"))
    val hideInboxCamera by toggle(default = false, icon = Vector.lucide("camera-off"))
}

object MessageSettings : SettingsGroup(TikTokStrings) {
    val removeForwardLimit by toggle(default = false, icon = Vector.lucide("share-2"))
}
