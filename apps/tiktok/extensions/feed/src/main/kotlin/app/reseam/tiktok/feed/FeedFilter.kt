// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedFilter")

package app.reseam.tiktok.feed

import app.reseam.bundle.ReseamPatches
import app.reseam.runtime.Export
import app.reseam.runtime.TextValue
import app.reseam.runtime.ToggleValue
import com.ss.android.ugc.aweme.feed.model.Aweme
import com.ss.android.ugc.aweme.feed.model.FeedItemList
import com.ss.android.ugc.aweme.follow.presenter.FollowFeed
import com.ss.android.ugc.aweme.friendstab.api.FriendsFeedResponse
import com.ss.android.ugc.aweme.search.pages.result.topsearch.core.model.SearchMixFeedList
import java.util.concurrent.ConcurrentHashMap

private val rules = ConcurrentHashMap<Rule, ToggleValue>()
private val limits = ConcurrentHashMap<Limit, TextValue>()

@Export
fun hide(rule: String, toggleKey: String, toggleDefault: Boolean) {
    rules[Rule.valueOf(rule)] = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
}

@Export
fun limit(limit: String, textKey: String, textDefault: String) {
    limits[Limit.valueOf(limit)] = TextValue(ReseamPatches.NAME, textKey, textDefault)
}

@Export
fun filter(list: FeedItemList?) {
    if (list == null) return
    list.items = list.items?.filterNot(::isHidden)
    if (rules[Rule.ADS]?.value == true) list.preloadAds = null
}

/** Removes hidden posts in place: the following feed returns the list it keeps appending to. */
@Export
fun filterFollowing(items: MutableList<FollowFeed?>?): MutableList<FollowFeed?>? {
    items?.removeAll { isHidden(it?.aweme) }
    return items
}

@Export
fun filterFriends(page: FriendsFeedResponse?) {
    page ?: return
    page.friendFeedData = page.friendFeedData?.filterNot { isHidden(it?.aweme) }
}

/** Removes hidden posts and, with ads hidden, ad cards from a search results page. */
@Export
fun filterSearch(page: SearchMixFeedList?) {
    page ?: return
    val hideAds = rules[Rule.ADS]?.value == true
    page.mItems =
        page.mItems?.filterNot { isHidden(it?.aweme) || (hideAds && it?.aiAdCard != null) }
}

private fun isHidden(aweme: Aweme?): Boolean {
    if (aweme == null) return false
    return rules.any { (rule, toggle) -> toggle.value && rule.matches(aweme) } ||
        limits.any { (limit, text) -> text.value.isNotBlank() && limit.matches(aweme, text.value) }
}
