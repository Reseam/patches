// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NavigationSlots")

package app.reseam.tiktok.navigation

import app.reseam.runtime.ChoiceValue
import app.reseam.runtime.Export
import app.reseam.tiktok.settings.NavigationSettings

private const val KEEP = "default"
private const val EMPTY = "none"
private const val DISCOVER = "discover"

private val bottomSlots =
    with(NavigationSettings) {
        listOf(
            navigationBarSlot1,
            navigationBarSlot2,
            navigationBarSlot3,
            navigationBarSlot4,
            navigationBarSlot5,
        )
    }

private val topSlots =
    with(NavigationSettings) {
        listOf(
            topBarSlot1,
            topBarSlot2,
            topBarSlot3,
            topBarSlot4,
            topBarSlot5,
            topBarSlot6,
            topBarSlot7,
            topBarSlot8,
        )
    }

@Volatile private var emptiedBottomTabs: List<Any> = emptyList()
@Volatile private var emptiedTopTabs: List<Any> = emptyList()

@Export
fun arrangeBottomTabs(tabs: MutableList<Any>, registry: Any) {
    emptiedBottomTabs = arrange(tabs, bottomSlots) { bottomTab(registry, it) }
}

@Export
fun arrangeTopTabs(tabs: MutableList<Any>, registry: Any) {
    emptiedTopTabs = arrange(tabs, topSlots) { topTab(registry, it) }
}

@Export external fun bottomTab(registry: Any, key: String): Any?

@Export external fun topTab(registry: Any, key: String): Any?

@Export fun isBottomTabEmptied(tab: Any?): Boolean = emptiedBottomTabs.any { it === tab }

/** Takes emptied tabs out of the top bar, except its last one: TikTok cannot show an empty bar. */
@Export
fun removeEmptiedTopTabs(nodes: MutableList<*>, tabs: MutableList<*>) {
    for (index in tabs.indices.reversed()) {
        if (tabs.size == 1) return
        if (emptiedTopTabs.none { it === tabs[index] }) continue
        nodes.removeAt(index)
        tabs.removeAt(index)
    }
}

/** Discover in the navigation bar opens the same search page as the button. */
@Export
fun hidesSearchButton(): Boolean =
    NavigationSettings.hideSearchButton.value || bottomSlots.any { it.value == DISCOVER }

/**
 * Puts each chosen tab in its slot and returns the tabs left in emptied slots. A tab already in the
 * bar trades places, since TikTok cannot open a tab its bar holds twice.
 */
private fun arrange(
    tabs: MutableList<Any>,
    slots: List<ChoiceValue>,
    find: (String) -> Any?,
): List<Any> {
    slots.zip(tabs.indices).forEach { (choice, slot) ->
        if (choice.value == KEEP || choice.value == EMPTY) return@forEach
        val tab = find(choice.value) ?: return@forEach
        val current = tabs.indexOfFirst { it === tab }
        if (current >= 0) tabs[current] = tabs[slot]
        tabs[slot] = tab
    }
    return tabs.zip(slots).filter { (_, choice) -> choice.value == EMPTY }.map { (tab, _) -> tab }
}
