// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.media

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.media.bindings.MediaViewer
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

private const val LISTING = "com.reddit.domain.model.listing.Listing"
private const val MEDIA_CONTEXT = "com.reddit.domain.model.media.MediaContext"
private const val LOAD_TRIGGER = "com.reddit.fullbleedplayer.analytics.loadlifecycle.LoadTrigger"

val keepViewerInCommunity = patch(RedditPatchStrings.keepViewerInCommunity) {
    description(RedditPatchStrings.keepViewerInCommunityDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionMedia, RedditSettings.keepViewerInCommunity))

    execute {
        // Reddit recommends posts around the community the viewer was opened from. It loads the next page by itself
        // when one adds no posts.
        gate(RedditSettings.keepViewerInCommunity) {
            loadMorePosts.points { invokeVirtual { owner(LISTING); name("getChildren") } }.all.forEach { children ->
                children.next { resultOf(Type.List) }.captureAs("posts", Type.List).after {
                    val opened = thisObject.fieldOfType(MEDIA_CONTEXT)
                    capture("posts").assign(MediaViewer.fromOpenedCommunity(capture("posts"), opened))
                }
            }
        }
    }
}

private val loadMorePosts = method("loadMorePosts") {
    hasParam(LOAD_TRIGGER)
    calls { owner(LISTING); name("getChildren") }
}
