// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SellerProfile")

package app.reseam.facebook.marketplace

import app.reseam.facebook.settings.MarketplaceSettings
import app.reseam.runtime.Export

// Marketplace's React Native seller page shows View profile only while this MobileConfig flag is on.
private const val FLAG = "qe_marketplace_commerce_profile_page:contextual_view_header_enabled"
private const val CONFIG = 49154.0
private const val PARAM = 15.0

@Export
fun forcesFlag(name: String?): Boolean = name == FLAG && MarketplaceSettings.showSellerProfiles.value

@Export
fun forcesSpec(config: Double, param: Double): Boolean =
    config == CONFIG && param == PARAM && MarketplaceSettings.showSellerProfiles.value
