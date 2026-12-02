// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.FeedSettings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patch.klass
import app.reseam.patches.facebook.core.IMMUTABLE_LIST_BUILDER

val hideStoryTray = patch(FacebookPatchStrings.hideStoryTray) {
    description(FacebookPatchStrings.hideStoryTrayDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, feedFilter)
    settings(
        facebookSettings,
        section(FacebookSettingsPages.Home, FacebookStrings.sectionFeed, FeedSettings.hideStoryTray, FeedSettings.hideStoriesInFeed, FeedSettings.hideComposer),
    )

    execute {
        hideInFeed(
            FeedRule(
                FeedSettings.hideStoriesInFeed,
                categories = listOf("FB_STORIES", "FB_STORIES_ENGAGEMENT", "MULTI_FB_STORIES_TRAY"),
                types = listOf(
                    "StoriesTrayFeedUnit",
                    "StoriesTopOfFeedTrayEquivalentFeedUnit",
                    "StoriesSingleBucketInlineViewerFeedUnit",
                    "StoriesOneColumnOneRowLargeTileFeedUnit",
                ),
            ),
            FeedRule(FeedSettings.hideComposer, types = listOf("InlineComposerFeedUnit", "FeedComposerFeedUnit")),
        )
        // Null is Home's own answer when the tray is turned off.
        gate(FeedSettings.hideStoryTray) {
            storyTrayAdapter.before { returnNull() }
        }
        gate(FeedSettings.hideComposer) {
            composerAdds.forEach { skip() }
        }
    }
}

private val storiesTray = klass("storiesTray") { strings("SectionsStoriesTrayAdapter.createRootSection") }

private val storyTrayAdapter = method("storyTrayAdapter") {
    hasParam(IMMUTABLE_LIST_BUILDER)
    returns(storiesTray.descriptor)
}

private val composerAdapter = method("composerAdapter") {
    inClass(klass(storyTrayAdapter.owner))
    calls(method("inlineComposer") { strings("EagerInlineComposerSectionAdapter.getInlineComposerSectionAdapter") })
}

// The builder rejects null, so the composer's section is left out of it instead.
private val composerAdds = method("homeAdapters") { strings("FeedCreateAdapters") }
    .points("composerAdds") { calls(composerAdapter); then(within = 3) { invokeVirtual { name("add") } } }

