// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MenuGroups")

package app.reseam.facebook.menu

import app.reseam.facebook.settings.MenuSettings
import app.reseam.runtime.Export

@Export
fun hides(group: Enum<*>?): Boolean = when (group?.name) {
    "UPSELL", "PRODUCTS_FROM_FACEBOOK" -> MenuSettings.hideMenuPromotions.value
    "HELP" -> MenuSettings.hideHelp.value
    "COMMUNITY_RESOURCES" -> MenuSettings.hideCommunityResources.value
    else -> false
}
