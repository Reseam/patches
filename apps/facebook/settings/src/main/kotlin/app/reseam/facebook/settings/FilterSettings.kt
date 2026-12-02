// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.text

object FilterSettings : SettingsGroup(FacebookStrings) {
    val hiddenWords by text(default = "", multiline = true, icon = Vector.lucide("text-search"), takesEffect = TakesEffect.IMMEDIATELY)
    val hiddenPeople by text(default = "", multiline = true, icon = Vector.lucide("user-x"), takesEffect = TakesEffect.IMMEDIATELY)
    val hiddenSites by text(default = "", multiline = true, icon = Vector.lucide("link-2-off"), takesEffect = TakesEffect.IMMEDIATELY)
}
