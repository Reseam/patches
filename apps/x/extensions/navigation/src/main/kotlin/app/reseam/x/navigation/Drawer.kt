// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Drawer")

package app.reseam.x.navigation

import app.reseam.runtime.Export
import app.reseam.x.settings.DrawerSettings

// Drawer items are Kotlin objects and data classes, so toString starts with the item's kept name.
private val hideToggles =
    mapOf(
        "Premium" to DrawerSettings.hideDrawerPremium,
        "Profile" to DrawerSettings.hideDrawerProfile,
        "Money" to DrawerSettings.hideDrawerMoney,
        "Calls" to DrawerSettings.hideDrawerCalls,
        "Communities" to DrawerSettings.hideDrawerCommunities,
        "Sports" to DrawerSettings.hideDrawerSports,
        "Bookmarks" to DrawerSettings.hideDrawerBookmarks,
        "Articles" to DrawerSettings.hideDrawerArticles,
        "CommunityNotes" to DrawerSettings.hideDrawerCommunityNotes,
        "OfflineVideos" to DrawerSettings.hideDrawerOffline,
        "OfflineHub" to DrawerSettings.hideDrawerOffline,
        "Lists" to DrawerSettings.hideDrawerLists,
        "Boost" to DrawerSettings.hideDrawerBoost,
        "Spaces" to DrawerSettings.hideDrawerSpaces,
        "Monetization" to DrawerSettings.hideDrawerMonetization,
        "CreatorStudio" to DrawerSettings.hideDrawerCreatorStudio,
        "Analytics" to DrawerSettings.hideDrawerAnalytics,
        "HelpCenter" to DrawerSettings.hideDrawerHelpCenter,
        "Feedback" to DrawerSettings.hideDrawerFeedback,
        "Accounts" to DrawerSettings.hideDrawerAccounts,
        "FollowRequests" to DrawerSettings.hideDrawerFollowRequests,
    )

// The Grok slot is the app, a bot or the default bot, depending on the account.
private val grokItems = setOf("GrokApp", "GrokBot", "DefaultGrokBot")

// Reseam's own entry sits on the Settings row, so Settings can't be hidden.
private const val SETTINGS = "Settings"

private val Any.itemName get() = toString().substringBefore('(')

@Export
fun visible(items: List<Any>): List<Any> {
    remember(items.map { it.itemName })
    val hidden = hiddenItems()
    return items.filterNot { hideToggles[it.itemName]?.value == true || it.itemName in hidden }
}

/** The items the drawer has shown that no switch names, Grok's and Settings aside. */
internal fun otherItems(): List<String> =
    DrawerSettings.seenDrawerItems.value.lines().filter { it.isNotEmpty() && it !in hideToggles && it !in grokItems && it != SETTINGS }.sorted()

internal fun hiddenItems(): Set<String> = DrawerSettings.hiddenDrawerItems.value.lines().filterTo(mutableSetOf()) { it.isNotEmpty() }

internal fun hide(item: String, hidden: Boolean) {
    val items = hiddenItems().let { if (hidden) it + item else it - item }
    DrawerSettings.hiddenDrawerItems.value = items.sorted().joinToString("\n")
}

private fun remember(names: List<String>) {
    val seen = DrawerSettings.seenDrawerItems.value.lines().filterTo(mutableSetOf()) { it.isNotEmpty() }
    if (seen.containsAll(names)) return
    DrawerSettings.seenDrawerItems.value = (seen + names).sorted().joinToString("\n")
}

@Export
fun withoutGrok(items: List<Any>): List<Any> = items.filterNot { it.itemName in grokItems }
