// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NavigationBar")

package app.reseam.x.navigation

import app.reseam.runtime.Export
import app.reseam.x.settings.NavigationSettings

// X always opens on Home, so a bar without it has no way back.
private const val HOME = "home"

// X has screens for these tabs and no longer puts them in the bar.
private val restorable = setOf("communities", "spaces")

// Drawer screens that can stand in the bar, in the order of the patch's shortcuts.
private val shortcuts = listOf("bookmarks", "profile", "settings")

// X knows a fixed set of tabs, so a shortcut takes the place of one the user left out.
private val placeholders = listOf("spaces", "communities", "grok", "explore")

private val slots = listOf(NavigationSettings.firstTab, NavigationSettings.secondTab, NavigationSettings.thirdTab, NavigationSettings.fourthTab, NavigationSettings.fifthTab)

private val Enum<*>.tab get() = name.lowercase()

/** The drawer item of the shortcut at [index]. Filled in by the patch. */
@Export external fun drawerItem(index: Int): Any

@Export
fun arrange(tabs: LinkedHashMap<Enum<*>, Any>, blank: Any): LinkedHashMap<Enum<*>, Any> {
    val all = tabs.keys.firstOrNull()?.declaringJavaClass?.enumConstants?.associateBy { it.tab } ?: return tabs
    val places = shortcutPlaces()
    val order = slots.map { it.value }.let { if (HOME in it) it else listOf(HOME) + it }
    return order.distinct()
        .mapNotNull { choice -> all[places[choice] ?: choice]?.let { choice to it } }
        .mapNotNull { (choice, tab) -> (tabs[tab] ?: blank.takeIf { choice in restorable || choice in shortcuts })?.let { tab to it } }
        .toMap(LinkedHashMap())
}

/** The drawer item standing in the place of [tab], or null for one of X's own tabs. */
@Export
fun shortcut(tab: Any): Any? {
    val shortcut = shortcutPlaces().entries.firstOrNull { it.value == (tab as Enum<*>).tab }?.key ?: return null
    return drawerItem(shortcuts.indexOf(shortcut))
}

/** The placeholder tab each chosen shortcut takes. */
private fun shortcutPlaces(): Map<String, String> {
    val chosen = slots.map { it.value }
    return shortcuts.filter { it in chosen }.zip(placeholders - chosen.toSet()).toMap()
}
