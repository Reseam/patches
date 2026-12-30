// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object AppearanceSettings : SettingsGroup(InstagramStrings) {
    val materialYou by toggle(default = false, icon = Vector.lucide("palette"))
    val settingsAsGear by toggle(default = false, icon = Vector.lucide("settings"))
    val hideRepostButtons by toggle(default = false, icon = Vector.lucide("repeat-2"))
    val hideReposts by toggle(default = false, icon = Vector.lucide("repeat"))
    val hideEngagementCounts by toggle(default = false, icon = Vector.lucide("heart-off"))
    val hideExploreGrid by toggle(default = false, icon = Vector.lucide("compass"))
    val hideInstants by toggle(default = false, icon = Vector.lucide("layers"))
    val hideInboxSuggestions by toggle(default = true, icon = Vector.lucide("user-minus"))
    val hideThreadsBadge by toggle(default = true, icon = Vector.lucide("at-sign"))
    val hideThreadsIcon by toggle(default = false, icon = Vector.lucide("at-sign"))
    val hideProfileSuggestions by toggle(default = true, icon = Vector.lucide("user-x"))
    val hideFollowButton by toggle(default = false, icon = Vector.lucide("user-plus"))
    val hideActivityBadge by toggle(default = false, icon = Vector.lucide("bell-dot"))
    val hideSavePopup by toggle(default = false, icon = Vector.lucide("bookmark"), takesEffect = TakesEffect.IMMEDIATELY)
    val hideNewGroupButton by toggle(default = false, icon = Vector.lucide("message-circle-plus"))
}
