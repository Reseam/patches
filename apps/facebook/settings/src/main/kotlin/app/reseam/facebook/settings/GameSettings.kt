// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object GameSettings : SettingsGroup(FacebookStrings) {
    val blockGameAds by toggle(default = true, icon = Vector.lucide("gamepad-2"))
    val rewardWithoutAd by toggle(default = false, icon = Vector.lucide("gift"))
}
