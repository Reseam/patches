// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.navigation

import app.reseam.runtime.ChoiceValue
import app.reseam.tiktok.settings.TikTokStrings

private const val KEEP = "default"
private const val EMPTY = "none"

private val tabNames =
    mapOf(
        "home" to { TikTokStrings.tabHome },
        "friends" to { TikTokStrings.tabFriends },
        "discover" to { TikTokStrings.tabDiscover },
        "mall" to { TikTokStrings.tabShop },
        "shoot" to { TikTokStrings.tabCreate },
        "inbox" to { TikTokStrings.tabInbox },
        "my_profile" to { TikTokStrings.tabProfile },
        "hot" to { TikTokStrings.tabForYou },
        "following" to { TikTokStrings.tabFollowing },
        "explore" to { TikTokStrings.tabCommunity },
        "nearby" to { TikTokStrings.tabLocal },
        "live" to { TikTokStrings.tabLive },
        "stem" to { TikTokStrings.tabStem },
    )

/** A bar whose tabs the user chooses per slot. [find] gives the tab of a key in TikTok's registry. */
internal class TabBar(
    private val slots: List<ChoiceValue>,
    private val find: (registry: Any, key: String) -> Any?,
) {
    private class Layout(
        val registry: Any,
        val defaults: List<Any>,
        val shown: List<Any>,
        val emptied: List<Any>,
    )

    @Volatile private var layout: Layout? = null

    fun arrange(tabs: MutableList<Any>, registry: Any) {
        val defaults = tabs.toList()
        place(tabs, registry)
        val (emptied, shown) =
            tabs.withIndex().partition { (slot) -> slots.getOrNull(slot)?.value == EMPTY }
        layout = Layout(registry, defaults, shown.map { it.value }, emptied.map { it.value })
    }

    fun chooses(key: String): Boolean = slots.any { it.value == key }

    fun shows(key: String): Boolean {
        val layout = layout ?: return true
        val tab = find(layout.registry, key)
        return layout.shown.any { it === tab }
    }

    fun isEmptied(tab: Any?): Boolean = layout?.emptied.orEmpty().any { it === tab }

    fun hasSlot(slot: Int): Boolean = layout?.let { slot in it.defaults.indices } ?: true

    /** The tab in a slot the user left alone, which a choice for another slot can have moved. */
    fun describe(slot: Int): String? {
        val layout = layout ?: return null
        if (slots[slot].value != KEEP || !hasSlot(slot)) return null
        val tab = layout.defaults.toMutableList().also { place(it, layout.registry) }[slot]
        val (_, name) =
            tabNames.entries.find { (key) -> find(layout.registry, key) === tab } ?: return null
        return if (tab === layout.defaults[slot]) TikTokStrings.slotDefaultTab(name()) else name()
    }

    /** A tab already in the bar trades places: TikTok cannot open a tab its bar holds twice. */
    private fun place(tabs: MutableList<Any>, registry: Any) {
        slots.zip(tabs.indices).forEach { (choice, slot) ->
            if (choice.value == KEEP || choice.value == EMPTY) return@forEach
            val tab = find(registry, choice.value) ?: return@forEach
            val current = tabs.indexOfFirst { it === tab }
            if (current >= 0) tabs[current] = tabs[slot]
            tabs[slot] = tab
        }
    }
}
