// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.feed

import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.TextSetting
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.tiktok.feed.bindings.FeedFilter

/**
 * Runs every For You, Following, Friends and search page through the feed filter, which applies the
 * rules patches register.
 */
val feedFilter = patch {
    compatibleWith(TIKTOK)

    execute {
        feedApi.all
            .also { check(it.isNotEmpty()) { "No For You feed loaders" } }
            .forEach { loader ->
                loader.after { FeedFilter.filter(result) }
                log.info("Feed filter: ${loader.descriptor} filters the For You feed it loads.")
            }

        fetchFeedList.after { FeedFilter.filter(result) }
        log.info("Feed filter: ${fetchFeedList.descriptor} filters the feed it fetches.")

        followingItems.after { returnValue(FeedFilter.filterFollowing(result)) }
        log.info("Feed filter: ${followingItems.descriptor} returns the filtered Following feed.")

        friendsPage.after { FeedFilter.filterFriends(result) }
        log.info("Feed filter: ${friendsPage.descriptor} filters the Friends feed page.")

        searchPage.after { FeedFilter.filterSearch(thisObject) }
        log.info("Feed filter: ${searchPage.descriptor} filters the search results page.")
    }
}

/** Hides posts [rule] matches while [toggle] is on. Requires [feedFilter]. */
fun PatchRuntime.hidePosts(toggle: ToggleSetting, rule: String) {
    appEntry { FeedFilter.hide(string(rule), string(toggle.key), bool(toggle.default)) }
}

/** Hides posts [limit] matches against the value of [setting]. Requires [feedFilter]. */
fun PatchRuntime.limitPosts(setting: TextSetting, limit: String) {
    appEntry { FeedFilter.limit(string(limit), string(setting.key), string(setting.default)) }
}
