// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object AdsSettings : SettingsGroup(XStrings, X_KEYS) {
    val hidePromotionPrompts by toggle(default = true, icon = Vector.lucide("rocket"))
    val hideAds by toggle(default = true, icon = Vector.lucide("megaphone-off"))
    val hidePremiumUpsells by toggle(default = true, icon = Vector.lucide("gem"))
    val hideAppOpenPaywall by toggle(default = true, icon = Vector.lucide("lock"))
    val unlockPremium by toggle(default = true, icon = Vector.lucide("badge-check"))
    val hideNotificationPrompts by toggle(default = true, icon = Vector.lucide("bell-off"))
    val hideMoney by toggle(default = false, icon = Vector.lucide("wallet"))
}
