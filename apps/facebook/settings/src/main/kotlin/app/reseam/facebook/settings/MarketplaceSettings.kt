// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object MarketplaceSettings : SettingsGroup(FacebookStrings) {
    val showSellerProfiles by toggle(default = true, icon = Vector.lucide("circle-user"))
    val fixListingGap by toggle(default = true, icon = Vector.lucide("fold-vertical"))
}
