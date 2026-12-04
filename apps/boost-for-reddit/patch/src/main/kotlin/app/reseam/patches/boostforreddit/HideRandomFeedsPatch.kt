// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.boostforreddit

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.redditclient.hideRandomFeedsFor
import app.reseam.redditclient.bindings.Views

val hideRandomFeeds = hideRandomFeedsFor(BOOST_FOR_REDDIT) {
    for (setting in listOf("pref_search_show_random", "pref_search_show_random_nsfw")) {
        method("showRandomSetting") {
            strings(setting)
            params()
            returns(Type.Boolean)
        }.alwaysReturn(false)
    }
    val randomItems = listOf("action_go_to_random", "action_go_to_random_nsfw").map { resources.id("id", it)?.toInt() ?: error("id/$it missing") }
    subredditMenu.after {
        for (item in randomItems) Views.hideItem(param(0), int(item))
    }
}

private val subredditMenu = klass("com.rubenmayayo.reddit.ui.submissions.subreddit.SubredditBaseActivity")
    .method("onCreateOptionsMenu")
