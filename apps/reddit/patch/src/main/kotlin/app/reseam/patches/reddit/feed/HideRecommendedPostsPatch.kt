// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.feed

import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.cellGroupMapper
import app.reseam.patches.reddit.core.feedElementClassNames
import app.reseam.patches.reddit.core.fieldAfter
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.feed.bindings.FeedElements
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

val hideRecommendedPosts = patch(RedditPatchStrings.hideRecommendedPosts) {
    description(RedditPatchStrings.hideRecommendedPostsDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionFeed, RedditSettings.hideRecommendedPosts))

    execute {
        val postElement = feedElementClassNames(listOf("PostElement(linkId="))
        gate(RedditSettings.hideRecommendedPosts) {
            cellGroupMapper.after {
                val context = paramOfType(recommendationContext.descriptor)
                whenNotNull(context) {
                    whenFalse(context.field(isSubscribed)) {
                        whenTrue(FeedElements.isAny(result, string(postElement))) { returnNull() }
                    }
                }
            }
        }
    }
}

private val recommendationContext = klass("recommendationContext") { strings("CellGroupRecommendationContext(name=") }

// Reddit gives posts from communities you follow a context too.
private val isSubscribed = fieldAfter(recommendationContext, ", isSubscribed=")
