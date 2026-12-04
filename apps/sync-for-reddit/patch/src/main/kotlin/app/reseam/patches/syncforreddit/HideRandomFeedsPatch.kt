// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.redditclient.hideRandomFeedsFor
import app.reseam.redditclient.bindings.Views

val hideRandomFeeds = hideRandomFeedsFor(SYNC_FOR_REDDIT) {
    for (setting in listOf("actions_random", "actions_random_nsfw")) {
        loadSettings.point { string(setting) }.next { resultOf(Type.Boolean) }
            .captureAs("shown").after { capture("shown").assign(bool(false)) }
    }
    val randomChip = resources.id("id", "chip_random")?.toLong() ?: error("id/chip_random missing")
    bindChips.point {
        invokeStatic { returns(Type.View) }
        argument(1) { literal(randomChip) }
    }.next { resultOf(Type.View) }
        .captureAs("chip").after { Views.hide(capture("chip")) }
}

private val loadSettings = method("loadSettings") {
    strings("actions_random", "actions_random_nsfw")
    returns("com.laurencedawson.reddit_sync.singleton.SettingsSingleton\$Settings")
}

private val bindChips = klass(
    "com.laurencedawson.reddit_sync.sections.posts.toolbar.chip_groups.DefaultSubredditChipGroup_ViewBinding",
).method("<init>")
