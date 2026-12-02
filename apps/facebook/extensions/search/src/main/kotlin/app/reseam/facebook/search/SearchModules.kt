// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SearchModules")

package app.reseam.facebook.search

import app.reseam.bundle.ReseamPatches
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue

// Ad modules Facebook's own ad check misses.
private val adRoles = setOf(
    "TOP_POSITION_SHOPPABLE_ADS",
    "MARKETPLACE_SEARCH_ADS",
    "MARKETPLACE_BOOSTED_LISTING_SEARCH_ADS",
    "SEARCH_ADS_DISCOVERY_HEADER",
    "SEARCH_ADS_FLOATING_SEE_MORE",
)

private var hiddenAds: ToggleValue? = null
private var hiddenMetaAi: ToggleValue? = null

@Export
fun hideAds(toggleKey: String, toggleDefault: Boolean) {
    hiddenAds = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
}

@Export
fun hideMetaAi(toggleKey: String, toggleDefault: Boolean) {
    hiddenMetaAi = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
}

@Export
fun hides(flaggedAd: Boolean, role: Enum<*>?): Boolean {
    val name = role?.name
    return hiddenAds?.value == true && (flaggedAd || name in adRoles) ||
        hiddenMetaAi?.value == true && name?.startsWith("AI_MODE") == true
}
