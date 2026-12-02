// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.feed.bindings.FeedFilter
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.FeedSettings
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.graphql.forceQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables

val hideSuggestions = patch(FacebookPatchStrings.hideSuggestions) {
    description(FacebookPatchStrings.hideSuggestionsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, feedFilter, queryVariables)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Home,
            FacebookStrings.sectionFeed,
            FeedSettings.hideSuggestedPosts,
            FeedSettings.hidePeopleYouMayKnow,
            FeedSettings.hideSuggestedGroups,
            FeedSettings.hideSuggestedPages,
            FeedSettings.hidePromotions,
            FeedSettings.hideSurveys,
            FeedSettings.hideMemories,
            FeedSettings.hideFriendRequests,
        ),
    )

    execute {
        appEntry {
            FeedFilter.hideRecommendations(string(FeedSettings.hideSuggestedPosts.key), bool(FeedSettings.hideSuggestedPosts.default))
        }
        forceQueryVariables(
            FeedSettings.hidePromotions,
            mapOf("should_include_promotion_unit_at_top" to false, "skip_story_promotions_info" to true),
        )
        hideInFeed(
            FeedRule(FeedSettings.hidePeopleYouMayKnow, types = listOf("PaginatedPeopleYouMayKnowFeedUnit")),
            FeedRule(
                FeedSettings.hideSuggestedGroups,
                types = listOf("GroupsYouShouldJoinFeedUnit", "PaginatedGroupsPeopleYouMayInviteFeedUnit"),
            ),
            FeedRule(
                FeedSettings.hideSuggestedPages,
                types = listOf(
                    "PagesYouMayLikeFeedUnit",
                    "PaginatedPagesYouMayLikeFeedUnit",
                    "PagesYouMayFollowFeedUnit",
                    "CreativePagesYouMayLikeFeedUnit",
                    "PYMLWithLargeImageFeedUnit",
                    "PymgfFeedUnit",
                    "FindPagesFeedUnit",
                    "SuggestedShowsFeedUnit",
                ),
            ),
            FeedRule(
                FeedSettings.hidePromotions,
                categories = listOf("ENGAGEMENT_QP", "FRIENDLY_FEED_PROMOTION", "HIGH_VALUE_PROMOTION", "LIMITED_PERSONALIZATION_NOTICE"),
                types = listOf(
                    "QuickPromotionFeedUnit",
                    "QuickPromotionNativeTemplateFeedUnit",
                    "ClientTriggeredQPFeedUnit",
                    "VibesRifuQuickPromotionFeedUnit",
                    "HatchImmersiveQuickPromotionFeedUnit",
                    "EndOfFeedUpsellCustomNTFeedUnit",
                ),
            ),
            FeedRule(
                FeedSettings.hideSurveys,
                types = listOf("SocialListPromptFeedUnit", "ResearchPollFeedUnit", "StoryGallerySurveyFeedUnit"),
            ),
            FeedRule(
                FeedSettings.hideMemories,
                types = listOf(
                    "GoodwillThrowbackFeedUnit",
                    "ThrowbackPromotionFeedUnit",
                    "ThrowbackPermalinkStoryFeedUnit",
                    "ThrowbackSectionHeaderFeedUnit",
                ),
            ),
            FeedRule(FeedSettings.hideFriendRequests, types = listOf("FriendRequestsFeedUnit")),
        )
    }
}
