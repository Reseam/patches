// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Tabs")

package app.reseam.messenger.navigation

import app.reseam.messenger.settings.NavigationSettings
import app.reseam.runtime.Export

// The tab list holds constants of Messenger's tab enum, which keep their names.
private val Any?.tabName get() = (this as Enum<*>).name

@Export
fun withoutTab(tabs: List<Any?>, name: String): List<Any?> = tabs.filterNot { it.tabName == name }

/** Adds the tab [name] after [previous]: in the middle when it is empty, at the end when null or missing. */
@Export
fun withTab(tabs: List<Any?>, name: String, previous: String?): List<Any?> {
    if (tabs.isEmpty() || tabs.any { it.tabName == name }) return tabs
    val tab = (tabs.first() as Enum<*>).declaringJavaClass.enumConstants.first { it.name == name }
    val index = when {
        previous == null -> tabs.size
        previous.isEmpty() -> tabs.size / 2
        else -> tabs.indexOfFirst { it.tabName == previous }.let { if (it < 0) tabs.size else it + 1 }
    }
    return tabs.toMutableList().apply { add(index, tab) }
}

@Export
fun hidesBadge(tab: String?): Boolean {
    if (!NavigationSettings.hideTabBadges.value) return false
    return when (tab) {
        "inbox" -> !NavigationSettings.keepChatsBadge.value
        "people" -> !NavigationSettings.keepPeopleBadge.value
        "jewel" -> !NavigationSettings.keepNotificationsBadge.value
        "more" -> !NavigationSettings.keepMenuBadge.value
        else -> true
    }
}
