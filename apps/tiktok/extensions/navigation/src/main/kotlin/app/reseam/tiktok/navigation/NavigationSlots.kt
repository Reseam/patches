// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("NavigationSlots")

package app.reseam.tiktok.navigation

import app.reseam.runtime.Export
import app.reseam.tiktok.settings.InterfaceSettings

private const val KEEP = "default"
private const val EMPTY = "none"
private const val DISCOVER = "discover"

private fun bottomSlots() =
    with(InterfaceSettings) {
        listOf(
            navigationBarSlot1.value,
            navigationBarSlot2.value,
            navigationBarSlot3.value,
            navigationBarSlot4.value,
            navigationBarSlot5.value,
        )
    }

private fun topSlots() =
    with(InterfaceSettings) {
        listOf(
            topBarSlot1.value,
            topBarSlot2.value,
            topBarSlot3.value,
            topBarSlot4.value,
            topBarSlot5.value,
            topBarSlot6.value,
            topBarSlot7.value,
            topBarSlot8.value,
        )
    }

// The tabs in emptied slots, compared by identity: TikTok creates each tab once per run.
@Volatile private var emptiedBottomTabs: List<Any> = emptyList()
@Volatile private var emptiedTopTabs: List<Any> = emptyList()

/** The key of the tab the user put in navigation bar [slot], or null to leave the slot as it is. */
@Export fun bottomTab(slot: Int): String? = chosenKey(bottomSlots().getOrNull(slot))

/** The key of the tab the user put in top bar [slot], or null to leave the slot as it is. */
@Export fun topTab(slot: Int): String? = chosenKey(topSlots().getOrNull(slot))

private fun chosenKey(choice: String?): String? = choice?.takeUnless { it == KEEP || it == EMPTY }

/** A copy of a bar's [tabs], for [settleBottomSlots] and [settleTopSlots]. */
@Export fun snapshot(tabs: Any?): Any? = (tabs as? List<*>)?.let { ArrayList(it) }

/** Puts [tab] in [slot] of [tabs], a bar's tabs in order. Without [tab] the slot keeps its own. */
@Export
fun place(tabs: Any?, slot: Int, tab: Any?) {
    if (tab == null || tabs !is MutableList<*> || slot !in tabs.indices) return
    @Suppress("UNCHECKED_CAST")
    (tabs as MutableList<Any?>)[slot] = tab
}

/**
 * Settles the navigation bar's [tabs] once each slot has its chosen tab, given the [original] ones,
 * and remembers the tabs of emptied slots.
 */
@Export
fun settleBottomSlots(tabs: Any?, original: Any?) {
    revertDuplicates(tabs, original)
    emptiedBottomTabs = emptiedTabs(tabs, bottomSlots())
}

/** Settles the top bar's [tabs] as [settleBottomSlots] does the navigation bar's. */
@Export
fun settleTopSlots(tabs: Any?, original: Any?) {
    revertDuplicates(tabs, original)
    emptiedTopTabs = emptiedTabs(tabs, topSlots())
}

// TikTok creates each tab once, and a bar showing one tab twice cannot open it: the last slot
// given a tab that is already in the bar gets its own back.
private fun revertDuplicates(tabs: Any?, original: Any?) {
    if (tabs !is MutableList<*> || original !is List<*> || tabs.size != original.size) return
    @Suppress("UNCHECKED_CAST") val slots = tabs as MutableList<Any?>
    while (true) {
        val duplicate =
            slots.indices.lastOrNull { slot ->
                slots[slot] !== original[slot] &&
                    slots.indices.any { it != slot && slots[it] === slots[slot] }
            } ?: return
        slots[duplicate] = original[duplicate]
    }
}

private fun emptiedTabs(tabs: Any?, slots: List<String>): List<Any> =
    (tabs as? List<*>)
        .orEmpty()
        .filterIndexed { slot, _ -> slots.getOrNull(slot) == EMPTY }
        .filterNotNull()

/** Whether [tab] is in a navigation bar slot the user emptied. */
@Export fun inEmptiedBottomSlot(tab: Any?): Boolean = emptiedBottomTabs.any { it === tab }

/**
 * Leaves the top bar's emptied tabs out. [tabs] holds the bar's tabs and [nodes] the node built for
 * each, in the same order. The last tab always stays, so the bar is never empty.
 */
@Export
fun removeEmptiedTopTabs(nodes: Any?, tabs: Any?) {
    if (nodes !is MutableList<*> || tabs !is MutableList<*>) return
    if (nodes.size != tabs.size) return

    var index = 0
    while (index < tabs.size && tabs.size > 1) {
        val tab = tabs[index]
        if (emptiedTopTabs.none { it === tab }) {
            index++
            continue
        }
        tabs.removeAt(index)
        nodes.removeAt(index)
    }
}

/** Whether the navigation bar shows Discover, making the search button at the top redundant. */
@Export fun showsDiscover(): Boolean = DISCOVER in bottomSlots()


