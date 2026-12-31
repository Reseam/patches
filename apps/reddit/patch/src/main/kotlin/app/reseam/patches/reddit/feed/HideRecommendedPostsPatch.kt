// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.feed

import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.cellGroupMapper
import app.reseam.patches.reddit.core.fieldAfter
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

val hideRecommendedPosts = patch(RedditPatchStrings.hideRecommendedPosts) {
    description(RedditPatchStrings.hideRecommendedPostsDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionFeed, RedditSettings.hideRecommendedPosts))

    execute {
        gate(RedditSettings.hideRecommendedPosts) {
            listOf(cellGroupMapper, postMapper).forEach { mapper ->
                mapper.after {
                    whenInstanceOf(result, contextOfPost.owner) {
                        val context = result.cast(contextOfPost.owner).call(contextOfPost)
                        whenNotNull(context) {
                            whenFalse(context.field(isSubscribed)) { returnNull() }
                        }
                    }
                }
            }
        }
    }
}

private val recommendationContext = klass("recommendationContext") { strings("CellGroupRecommendationContext(name=") }

// Reddit gives posts from communities you follow a context too.
private val isSubscribed = fieldAfter(recommendationContext, ", isSubscribed=")

private val contextOfPost = method("contextOfPost") {
    flags(AccessFlags.ABSTRACT)
    params()
    returns(recommendationContext.descriptor)
}

// Not every post comes in a cell group.
private val postMapper = method("postMapper") {
    calls(method("mapPost") { strings("null_mapping_result"); hasParam("kotlin.jvm.functions.Function1") })
}
