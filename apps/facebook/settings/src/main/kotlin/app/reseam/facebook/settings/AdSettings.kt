// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object AdSettings : SettingsGroup(FacebookStrings) {
    val hideFeedAds by toggle(default = true, icon = Vector.lucide("megaphone-off"))
    val hideProfileAds by toggle(default = true, icon = Vector.lucide("user-x"))
    val hideReelsAds by toggle(default = true, icon = Vector.lucide("clapperboard"))
    val hideStoryAds by toggle(default = true, icon = Vector.lucide("circle-off"))
    val hideSearchAds by toggle(default = true, icon = Vector.lucide("search-x"))
    val hideMarketplaceAds by toggle(default = true, icon = Vector.lucide("store"))
    val hideAffiliateLinks by toggle(default = true, icon = Vector.lucide("shopping-bag"))
}
