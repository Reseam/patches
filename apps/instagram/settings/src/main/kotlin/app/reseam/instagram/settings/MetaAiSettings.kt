// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object MetaAiSettings : SettingsGroup(InstagramStrings) {
    val hideInExploreSearch by toggle(default = true, icon = Vector.lucide("search-x"))
    val hideInDirect by toggle(default = true, icon = Vector.lucide("message-circle-off"))
    val hideInPosts by toggle(default = true, icon = Vector.lucide("bot-off"))
    val hideMuse by toggle(default = false, icon = Vector.lucide("sparkles"))
}
