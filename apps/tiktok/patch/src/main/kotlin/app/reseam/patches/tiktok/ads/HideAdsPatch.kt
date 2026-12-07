// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.ads

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.patches.tiktok.feed.feedFilter
import app.reseam.patches.tiktok.feed.hidePosts
import app.reseam.tiktok.settings.FeedSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideAds =
    patch(TikTokPatchStrings.hideAds) {
        description(TikTokPatchStrings.hideAdsDescription)
        compatibleWith(TIKTOK)
        dependsOn(feedFilter)
        settings(
            tiktokSettings,
            section(TikTokSettingsPages.Feed, TikTokStrings.sectionAds, FeedSettings.hideAds),
        )

        execute {
            hidePosts(FeedSettings.hideAds, "ADS")
            gate(FeedSettings.hideAds) {
                midFeedAd.alwaysReturnNull()
                log.info("Ads: ${midFeedAd.descriptor} returns no ad between feed posts.")

                profileFeedAdFetch.alwaysReturn()
                log.info("Ads: ${profileFeedAdFetch.descriptor} skips fetching profile feed ads.")

                splashAdsEnabled.alwaysReturn(false)
                log.info("Ads: ${splashAdsEnabled.descriptor} disables the splash ad at app start.")
            }
        }
    }
