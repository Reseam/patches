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
    val hideStreakMessages by toggle(default = false, icon = Vector.lucide("flame"))
    val disableStreakAnimation by toggle(default = false, icon = Vector.lucide("party-popper"))
    val hideLikeMessages by toggle(default = false, icon = Vector.lucide("heart-off"))
    val hideChatSuggestions by toggle(default = false, icon = Vector.lucide("lightbulb-off"))
    val hideStickerSuggestions by toggle(default = false, icon = Vector.lucide("sticker"))
    val hideMessageButtons by toggle(default = false, icon = Vector.lucide("reply"))
    val hideNewGroupShare by toggle(default = false, icon = Vector.lucide("users-round"))
    val removeForwardLimit by toggle(default = false, icon = Vector.lucide("share-2"))
}
