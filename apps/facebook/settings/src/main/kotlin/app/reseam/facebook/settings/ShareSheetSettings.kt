// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object ShareSheetSettings : SettingsGroup(FacebookStrings) {
    val hideCopyLink by toggle(default = false, icon = Vector.lucide("link"))
    val hideAddToStory by toggle(default = false, icon = Vector.lucide("circle-plus"))
    val hideGroups by toggle(default = false, icon = Vector.lucide("users-round"))
    val hideSuggestedPeople by toggle(default = false, icon = Vector.lucide("user-x"))
    val hideMessenger by toggle(default = false, icon = Vector.lucide("message-circle"))
    val hideWhatsApp by toggle(default = false, icon = Vector.lucide("phone"))
    val hideInstagram by toggle(default = false, icon = Vector.lucide("camera"))
    val hideThreads by toggle(default = false, icon = Vector.lucide("at-sign"))
    val hideOtherApps by toggle(default = false, icon = Vector.lucide("share-2"))
    val hideMetaAi by toggle(default = false, icon = Vector.lucide("bot-off"))
    val hideRemix by toggle(default = false, icon = Vector.lucide("shuffle"))
    val hideWatchTogether by toggle(default = false, icon = Vector.lucide("tv"))
}
