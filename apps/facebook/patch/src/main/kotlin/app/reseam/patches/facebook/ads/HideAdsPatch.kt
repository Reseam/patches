// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.ads

import app.reseam.facebook.ads.bindings.ReelsAds
import app.reseam.facebook.marketplace.bindings.MarketplaceAds
import app.reseam.facebook.search.bindings.SearchModules
import app.reseam.facebook.settings.AdSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.IMMUTABLE_LIST
import app.reseam.patches.facebook.core.PLAYER_ORIGIN
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.feed.FeedRule
import app.reseam.patches.facebook.feed.feedFilter
import app.reseam.patches.facebook.feed.hideInFeed
import app.reseam.patches.facebook.graphql.disableQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables
import app.reseam.patches.facebook.search.searchModuleFilter
import app.reseam.patch.after
import app.reseam.patches.facebook.core.GRAPHQL_STORY


private const val COLLECTION = "java.util.Collection"

// The feed logs PROMOTION edges as ads, the same way as SPONSORED ones.
private val FEED_AD_CATEGORIES = listOf("SPONSORED", "PROMOTION")

val hideAds = patch(FacebookPatchStrings.hideAds) {
    description(FacebookPatchStrings.hideAdsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, feedFilter, searchModuleFilter, queryVariables)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Ads,
            FacebookStrings.sectionAds,
            AdSettings.hideFeedAds,
            AdSettings.hideProfileAds,
            AdSettings.hideReelsAds,
            AdSettings.hideStoryAds,
            AdSettings.hideSearchAds,
            AdSettings.hideMarketplaceAds,
            AdSettings.hideAffiliateLinks,
        ),
    )

    execute {
        hideInFeed(FeedRule(AdSettings.hideFeedAds, categories = FEED_AD_CATEGORIES))
        disableQueryVariables(AdSettings.hideFeedAds, "should_fetch_comment_ads_cta_fragment", "should_fetch_sponsored_bumpers")
        disableQueryVariables(AdSettings.hideAffiliateLinks, "fetch_affiliate_link_comment_card")
        appEntry { SearchModules.hideAds(string(AdSettings.hideSearchAds.key), bool(AdSettings.hideSearchAds.default)) }
        gate(AdSettings.hideProfileAds) {
            profileAdRow.after { whenNotNull(capture("sponsored")) { returnNull() } }
        }
        ReelsAds.isAd.implement {
            whenInstanceOf(param(0), reelAdItem.descriptor) { returnTrue() }
            returnFalse()
        }
        gate(AdSettings.hideReelsAds) {
            reelPageAnnounce.before { paramOfType(COLLECTION).assign(ReelsAds.page(paramOfType(COLLECTION))) }
            reelItemPlace.before { whenTrue(ReelsAds.isAdItem(param(0))) { returnVoid() } }
            reelPageInserts.forEach { before { paramOfType(COLLECTION).assign(ReelsAds.page(paramOfType(COLLECTION))) } }
            // The field is final, so only the section's own constructor may write it.
            klass(reelSectionItems.owner).method("<init>") { hasParam(Type.List) }.after {
                thisObject.set(reelSectionItems, ReelsAds.sectionItems(param(1)))
            }
            reelsAdPoolVends.forEach { alwaysReturnNull() }
            shortsAdPoolVend.alwaysReturnNull()
            inheritedAdPoolVend.before { whenInstanceOf(thisObject, shortsAdPool.descriptor) { returnNull() } }
            listOf(reelsAdInsert, shortsRealtimeAdInsert, sfdAdInsert, profileReelsAdQuery, reelsVideoAdQuery, extendedAdBreakFetch)
                .forEach { it.alwaysReturn() }
            videoAdBreakFetches.forEach { alwaysReturn() }
        }
        gate(AdSettings.hideStoryAds) {
            storyAdSources.forEach { it.before { returnValue(paramOfType(IMMUTABLE_LIST)) } }
        }
        gate(AdSettings.hideMarketplaceAds) {
            marketplaceVideoAd.alwaysReturnNull()
            reactPostBody.after { capture("body").assign(MarketplaceAds.body(capture("request"), capture("body"))) }
        }
        gate(AdSettings.hideAffiliateLinks) {
            reelAffiliateCard.alwaysReturn(false)
        }
    }
}

// GraphQL model fields are keyed by their name's hash.
private val storySponsoredData = method("storySponsoredData") {
    inClass(klass(GRAPHQL_STORY))
    literals("sponsored_data".hashCode().toLong())
}

private val profileAdRow = method("profileTimelineRow") { strings("Creating a Stories in Profile Timeline unit not successful") }
    .point { calls(storySponsoredData) }
    .next { resultOf() }
    .captureAs("sponsored")

// Each splices its own buckets into the viewer's list; returning the list unchanged adds none.
private val storyAdSources = listOf(
    method("mainStoryAds") {
        strings("uninsertedMainAdsQueue")
        returns(IMMUTABLE_LIST)
    },
    method("paginatingStoryAds") { strings("AdPaginatingBucketStaticInsertionDataSource.getBuckets") },
    method("inorganicStoryClash") { strings("handling_inorganic_clash") },
    method("storyMidCards") { strings("StoryViewerMidCardDataSource.getBuckets") },
)

private val reelOverlay = klass("reelOverlay") { enumConstants("BANNER_AD_CAROUSEL", "B2MV_HORIZON_WORLD_UPSELL") }

private val affiliateEyebrow = reelOverlay.enumConstant("AFFILIATE_EYEBROW")

private val reelAffiliateCard = method("reelOverlays") {
    accesses { owner(affiliateEyebrow.owner); name(affiliateEyebrow.name) }
    hasParam(FB_USER_SESSION)
}.point { field { owner(affiliateEyebrow.owner); name(affiliateEyebrow.name) } }
    .previous { invokeStatic { returns(Type.Boolean); hasParam(PLAYER_ORIGIN) } }
    .callee("reelAffiliateCard")
