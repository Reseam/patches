// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("TopTabs")

package app.reseam.tiktok.navigation

import app.reseam.runtime.Export
import app.reseam.tiktok.settings.InterfaceSettings

private const val AWEME_PACKAGE = "com.ss.android.ugc.aweme"

// The Community tab is the Explore tab, renamed in some regions.
private fun hidden(tab: Any): Boolean =
    when (tab.javaClass.name) {
        "$AWEME_PACKAGE.feed.ui.foryoutab.ForYouTabProtocol" -> InterfaceSettings.hideForYouTab.value
        "$AWEME_PACKAGE.feed.ui.FollowTabProtocol" -> InterfaceSettings.hideFollowingTab.value
        "$AWEME_PACKAGE.explore.entrance.ExploreXTabProtocol" ->
            InterfaceSettings.hideCommunityTab.value
        "$AWEME_PACKAGE.ecommerce.mall.ShopTopTabProtocol" -> InterfaceSettings.hideShopTab.value
        "$AWEME_PACKAGE.friendstab.tab.FriendTopTabProtocol" -> InterfaceSettings.hideFriendsTab.value
        "com.ss.android.ugc.nearby.tab.NearbyTabProtocol" -> InterfaceSettings.hideLocalTab.value
        "$AWEME_PACKAGE.toptab.LiveTabProtocol" -> InterfaceSettings.hideLiveTab.value
        "$AWEME_PACKAGE.stemfeed.ui.tab.StemTabProtocol" -> InterfaceSettings.hideStemTab.value
        else -> false
    }

/**
 * Leaves hidden tabs out of the top bar. [tabs] holds the bar's tabs and [nodes] the node built for
 * each, in the same order. The last tab always stays, so the bar is never empty.
 */
@Export
fun removeHiddenTabs(nodes: Any?, tabs: Any?) {
    if (nodes !is MutableList<*> || tabs !is MutableList<*>) return
    if (nodes.size != tabs.size) return

    for (index in tabs.indices.reversed()) {
        if (tabs.size == 1) return

        val tab = tabs[index] ?: continue
        if (!hidden(tab)) continue

        tabs.removeAt(index)
        nodes.removeAt(index)
    }
}
