// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object UpsellSettings : SettingsGroup(FacebookStrings) {
    val hideEdits by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideImagine by toggle(default = false, icon = Vector.lucide("wand-sparkles"))
    val hideVisualSearch by toggle(default = false, icon = Vector.lucide("scan-search"))
    val hideAvatarPrompts by toggle(default = false, icon = Vector.lucide("circle-user"))
    val hideThreadsFollows by toggle(default = false, icon = Vector.lucide("at-sign"))
}
