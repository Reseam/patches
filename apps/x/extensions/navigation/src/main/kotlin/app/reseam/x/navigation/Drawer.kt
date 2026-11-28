// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Drawer")

package app.reseam.x.navigation

import app.reseam.runtime.Export
import app.reseam.x.settings.XSettings

// Drawer items are Kotlin objects and data classes, so toString starts with the item's kept name.
private val hideToggles =
    mapOf(
        "Premium" to XSettings.hideDrawerPremium,
        "Money" to XSettings.hideDrawerMoney,
        "Communities" to XSettings.hideDrawerCommunities,
        "Sports" to XSettings.hideDrawerSports,
        "Bookmarks" to XSettings.hideDrawerBookmarks,
        "CommunityNotes" to XSettings.hideDrawerCommunityNotes,
        "OfflineVideos" to XSettings.hideDrawerOffline,
        "OfflineHub" to XSettings.hideDrawerOffline,
        "Lists" to XSettings.hideDrawerLists,
        "Boost" to XSettings.hideDrawerBoost,
        "Spaces" to XSettings.hideDrawerSpaces,
        "Monetization" to XSettings.hideDrawerMonetization,
        "CreatorStudio" to XSettings.hideDrawerCreatorStudio,
        "Analytics" to XSettings.hideDrawerAnalytics,
        "HelpCenter" to XSettings.hideDrawerHelpCenter,
        "Feedback" to XSettings.hideDrawerFeedback,
    )

// The Grok slot is the app, a bot or the default bot, depending on the account.
private val grokItems = setOf("GrokApp", "GrokBot", "DefaultGrokBot")

private val Any.itemName get() = toString().substringBefore('(')

@Export
fun visible(items: List<Any>): List<Any> = items.filterNot { hideToggles[it.itemName]?.value == true }

@Export
fun withoutGrok(items: List<Any>): List<Any> = items.filterNot { it.itemName in grokItems }
