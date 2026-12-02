// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object MenuSettings : SettingsGroup(FacebookStrings) {
    val hideMenuPromotions by toggle(default = true, icon = Vector.lucide("badge-percent"))
    val hideShortcuts by toggle(default = false, icon = Vector.lucide("bookmark-x"))
    val hideHelp by toggle(default = false, icon = Vector.lucide("circle-question-mark"))
    val hideCommunityResources by toggle(default = false, icon = Vector.lucide("library"))
    val hideCreatePage by toggle(default = false, icon = Vector.lucide("file-plus"))
    val hideMetaAiShortcut by toggle(default = true, icon = Vector.lucide("bot-off"))
    val keepSettingsExpanded by toggle(default = false, icon = Vector.lucide("chevrons-up-down"))
}
