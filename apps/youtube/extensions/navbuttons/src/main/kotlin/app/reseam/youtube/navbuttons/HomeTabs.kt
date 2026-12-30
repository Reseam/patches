// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HomeTabs")

package app.reseam.youtube.navbuttons

import app.reseam.runtime.Export
import app.reseam.youtube.navigation.NavigationBar.NavigationButton
import app.reseam.youtube.navigation.PageTab
import app.reseam.youtube.navigation.decode
import app.reseam.youtube.navigation.encode
import app.reseam.youtube.settings.AppearanceSettings

@Export
fun arrange(tabs: Collection<Any>): Collection<Any> =
    when (AppearanceSettings.homeTabs.value) {
        "NEW" -> withFeedTabs(tabs)
        "OLD" -> withoutFeedTabs(tabs)
        // YouTube sends the old cards without tabs, which would leave no way to Subscriptions.
        else -> if (AppearanceSettings.videoCards.value == "OLD" && !sentWithSubscriptions) withFeedTabs(tabs) else tabs
    }

private fun withFeedTabs(tabs: Collection<Any>): Collection<Any> {
    val home = tabs.singleOrNull()?.let { PageTab(encode(it)) } ?: return tabs
    return if (home.button == NavigationButton.HOME) decode(homeWithFeedTabs(home)) else tabs
}

// Channels and other pages have tabs too.
private fun withoutFeedTabs(tabs: Collection<Any>): Collection<Any> {
    if (tabs.size < 2) return tabs
    val pages = tabs.map { PageTab(encode(it)) }
    val home = pages.indexOfFirst { it.button == NavigationButton.HOME }
    if (home < 0) return tabs
    val selected = pages.indexOfFirst { it.isSelected }
    return listOf(tabs.elementAt(if (selected < 0) home else selected))
}
