// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.feed

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patches.tiktok.core.FEED_ITEM_LIST

internal val feedApi =
    klass("com.ss.android.ugc.aweme.feed.api.FeedApi").methods("feedApi") {
        returns(FEED_ITEM_LIST)
    }

internal val fetchFeedList =
    klass("com.ss.android.ugc.aweme.feed.FeedApiService").method("fetchFeedList")

// Of the Friends feed request's callers, only the page loader returns the parsed response.
internal val friendsPage =
    method("friendsPage") {
        calls { name("getFriendsFeedListEnhance") }
        returns("com.ss.android.ugc.aweme.friendstab.api.FriendsFeedResponse")
    }

internal val searchPage =
    klass("com.ss.android.ugc.aweme.search.pages.result.topsearch.core.model.SearchMixFeedList")
        .method("setRequestId")

internal val followingItems =
    klass("com.ss.android.ugc.aweme.follow.presenter.FollowFeedList").method("getItems")
