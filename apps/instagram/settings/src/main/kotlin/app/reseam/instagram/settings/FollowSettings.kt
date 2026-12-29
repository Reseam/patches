// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.toggle

object FollowSettings : SettingsGroup(InstagramStrings) {
    val followsYouIndicator by toggle(default = true, icon = Vector.lucide("user-check"))
    val rememberFollowers by toggle(default = true, icon = Vector.lucide("users"), takesEffect = TakesEffect.IMMEDIATELY)
    val formerFollowers by action(icon = Vector.lucide("user-minus"))
}
