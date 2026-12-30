// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NavigationSlots")

package app.reseam.tiktok.navigation

import app.reseam.runtime.Export
import app.reseam.tiktok.settings.NavigationSettings

private const val DISCOVER = "discover"
private const val SHOP = "mall"

private val bottomBar =
    with(NavigationSettings) {
        TabBar(
            listOf(
                navigationBarSlot1,
                navigationBarSlot2,
                navigationBarSlot3,
                navigationBarSlot4,
                navigationBarSlot5,
            ),
            ::bottomTab,
        )
    }

private val topBar =
    with(NavigationSettings) {
        TabBar(
            listOf(
                topBarSlot1,
                topBarSlot2,
                topBarSlot3,
                topBarSlot4,
                topBarSlot5,
                topBarSlot6,
                topBarSlot7,
                topBarSlot8,
            ),
            ::topTab,
        )
    }

@Export
fun arrangeBottomTabs(tabs: MutableList<Any>, registry: Any) = bottomBar.arrange(tabs, registry)

@Export fun arrangeTopTabs(tabs: MutableList<Any>, registry: Any) = topBar.arrange(tabs, registry)

@Export external fun bottomTab(registry: Any, key: String): Any?

@Export external fun topTab(registry: Any, key: String): Any?

@Export fun describeBottomSlot(slot: Int): String? = bottomBar.describe(slot)

@Export fun describeTopSlot(slot: Int): String? = topBar.describe(slot)

@Export fun hasBottomSlot(slot: Int): Boolean = bottomBar.hasSlot(slot)

@Export fun hasTopSlot(slot: Int): Boolean = topBar.hasSlot(slot)

@Export fun isBottomTabEmptied(tab: Any?): Boolean = bottomBar.isEmptied(tab)

/** Takes emptied tabs out of the top bar, except its last one: TikTok cannot show an empty bar. */
@Export
fun removeEmptiedTopTabs(nodes: MutableList<*>, tabs: MutableList<*>) {
    for (index in tabs.indices.reversed()) {
        if (tabs.size == 1) return
        if (!topBar.isEmptied(tabs[index])) continue
        nodes.removeAt(index)
        tabs.removeAt(index)
    }
}

@Export fun bottomBarShowsShop(): Boolean = bottomBar.shows(SHOP)

@Export fun topBarShowsShop(): Boolean = topBar.shows(SHOP)

/** Discover in the navigation bar opens the same search page as the button. */
@Export
fun hidesSearchButton(): Boolean =
    NavigationSettings.hideSearchButton.value || bottomBar.chooses(DISCOVER)
