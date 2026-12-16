// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.privacy

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.patches.reddit.core.unitInstance
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

// What saves one entry of each history, named by the coroutine it starts. Reddit is moving searches to the second writer.
private val HISTORIES = mapOf(
    RedditSettings.pauseSearchHistory to listOf(
        "com.reddit.search.repository.RedditSearchRepository\$saveQuery\$2",
        "com.reddit.search.history.local.RedditSearchHistoryWriter\$save\$1",
    ),
    RedditSettings.pausePostHistory to listOf("com.reddit.link.impl.data.repository.RedditLinkRepository\$markLinkAsRead\$2"),
    RedditSettings.pauseCommunityHistory to
        listOf("com.reddit.data.repository.RedditSubredditRepository\$addOrUpdateRecentSubreddit\$2"),
)

val pauseHistory = patch(RedditPatchStrings.pauseHistory) {
    description(RedditPatchStrings.pauseHistoryDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionHistory, *HISTORIES.keys.toTypedArray()))

    execute {
        HISTORIES.forEach { (setting, coroutines) ->
            gate(setting) {
                coroutines.forEach { starterOf(it).before { returnValue(staticField(unitInstance)) } }
            }
        }
    }
}

private fun starterOf(coroutine: String) = method("starter of $coroutine") {
    calls(klass(coroutine).method("<init>"))
    returns(Type.Object)
}
