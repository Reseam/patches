// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.FeedSettings
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.graphql.disableQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables

val hideReelsInHome = patch(FacebookPatchStrings.hideReelsInHome) {
    description(FacebookPatchStrings.hideReelsInHomeDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, feedFilter, queryVariables)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionFeed, FeedSettings.hideReels))

    execute {
        hideInFeed(
            FeedRule(
                FeedSettings.hideReels,
                categories = listOf("FB_SHORTS", "FB_SHORTS_FALLBACK", "END_OF_FEED_REELS"),
                types = listOf("TopicTagReelsTrayFeedUnit", "FBShortsMidCardFeedUnit"),
            ),
        )
        disableQueryVariables(FeedSettings.hideReels, "should_fetch_fb_reels_ifu")
        gate(FeedSettings.hideReels) {
            endOfFeedReelsInsert.alwaysReturn()
        }
    }
}

// Adds the Reels unit before the end of the feed, after the funnel.
private val endOfFeedReelsInsert = method("endOfFeedReelsInsert") { strings("pre_eof_ifu_") }
