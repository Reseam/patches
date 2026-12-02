// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Tabs")

package app.reseam.facebook.navigation

import app.reseam.facebook.settings.NavigationSettings
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import com.google.common.collect.ImmutableList

private const val DEFAULT = "default"

private val tabClasses = mapOf(
    "feed" to listOf("com.facebook.feed.tab.FeedTab"),
    "video" to listOf("com.facebook.video.videohome.tab.WatchTab"),
    "marketplace" to listOf("com.facebook.marketplace.tab.MarketplaceTab"),
    "friends" to listOf("com.facebook.friending.tab.FriendRequestsTab"),
    "notifications" to listOf("com.facebook.notifications.tab.NotificationsTab"),
    "menu" to listOf("com.facebook.bookmark.tab.BookmarkTab"),
    "groups" to listOf("com.facebook.groups.targetedtab.groupstabtag.GroupsTargetedTab"),
    "profile" to listOf("com.facebook.timeline.dashboard.tab.TimelineTab"),
    "feeds" to listOf("com.facebook.feed.feedstab.tab.FeedsTab", "com.facebook.feed.filters.tab.MostRecentFeedTab"),
    "search" to listOf("com.facebook.search.tab.SearchTab"),
    "saved" to listOf("com.facebook.saved2.tab.SavedTab"),
    "events" to listOf("com.facebook.events.targetedtab.EventsTab"),
    "gaming" to listOf("com.facebook.games.tab.GamesTab", "com.facebook.games.tab.GamesTabWithSNESControllerIcon"),
    "dating" to listOf("com.facebook.gemstone.tab.GemstoneTab"),
    "jobs" to listOf("com.facebook.jobsv2.tab.JobsV2Tab"),
    "professional" to listOf(
        "com.facebook.professionaldashboard.tab.ProfessionalDashboardTab",
        "com.facebook.professionaldashboard.tab.ProfessionalDashboardTabWithoutComponentHelper",
    ),
    "creator" to listOf("com.facebook.creator.tab.CreatorToolComposerTab"),
    "ad_center" to listOf("com.facebook.adinterfaces.adcenter.AdCenterTab"),
    "discover" to listOf("com.facebook.notifications.discoverhub.tab.DiscoverHubTab"),
)

private val hiddenTabs: Map<String, ToggleValue> = with(NavigationSettings) {
    mapOf(
        "video" to hideVideoTab, "marketplace" to hideMarketplaceTab, "friends" to hideFriendsTab,
        "notifications" to hideNotificationsTab, "groups" to hideGroupsTab, "profile" to hideProfileTab,
        "feeds" to hideFeedsTab, "search" to hideSearchTab, "saved" to hideSavedTab, "events" to hideEventsTab,
        "gaming" to hideGamingTab, "dating" to hideDatingTab, "jobs" to hideJobsTab,
        "professional" to hideProfessionalTab, "creator" to hideCreatorTab, "ad_center" to hideAdCenterTab,
        "discover" to hideDiscoverTab,
    )
}

private val hiddenBadges: Map<String, ToggleValue> = with(NavigationSettings) {
    mapOf(
        "video" to hideVideoBadge, "marketplace" to hideMarketplaceBadge, "friends" to hideFriendsBadge,
        "notifications" to hideNotificationsBadge, "groups" to hideGroupsBadge, "menu" to hideMenuBadge,
        "profile" to hideProfileBadge, "feeds" to hideFeedsBadge, "gaming" to hideGamingBadge,
    )
}

// The tabs a focused app keeps, with the one it opens on first.
private val focusTabs = mapOf(
    "marketplace" to listOf("marketplace", "notifications", "profile", "menu"),
    "events" to listOf("events", "notifications", "profile", "menu"),
)

private fun keyOf(tab: Any?): String? = tab?.javaClass?.name?.let { name -> tabClasses.entries.firstOrNull { name in it.value }?.key }

@Export
fun arrange(tabs: ImmutableList<Any?>): ImmutableList<Any?> {
    val focus = focusTabs[NavigationSettings.focus.value]
    val kept = tabs.filter { tab ->
        val key = keyOf(tab)
        if (focus != null) key in focus else key == null || hiddenTabs[key]?.value != true
    }
    val order = with(NavigationSettings) { listOf(firstTab, secondTab, thirdTab, fourthTab, fifthTab, sixthTab) }.map { it.value }.filter { it != DEFAULT }
    val arranged = order.mapNotNull { key -> kept.firstOrNull { keyOf(it) == key } }.distinct() + kept.filter { keyOf(it) !in order }
    return if (arranged == tabs) tabs else ImmutableList.copyOf(arranged)
}

@Export
fun startIndex(tabs: List<Any?>, current: Int): Int {
    val start = focusTabs[NavigationSettings.focus.value]?.first() ?: NavigationSettings.startupTab.value
    return tabs.indexOfFirst { keyOf(it) == start }.takeIf { it >= 0 } ?: current
}

@Export
fun hidesBadge(tab: Any?): Boolean = hiddenBadges[keyOf(tab)]?.value == true
