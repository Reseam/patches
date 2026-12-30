// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.feed

import app.reseam.patch.patch
import app.reseam.patch.settings.TextSetting
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.FeedFilterSettings
import app.reseam.tiktok.settings.TikTokStrings

private val LIMITS: Map<TextSetting, String> =
    mapOf(
        FeedFilterSettings.hiddenAuthors to "AUTHORS",
        FeedFilterSettings.hiddenHashtags to "HASHTAGS",
        FeedFilterSettings.hiddenKeywords to "KEYWORDS",
        FeedFilterSettings.hiddenSounds to "SOUNDS",
        FeedFilterSettings.onlyRegions to "ONLY_REGIONS",
        FeedFilterSettings.hiddenRegions to "HIDDEN_REGIONS",
        FeedFilterSettings.minimumViews to "MINIMUM_VIEWS",
        FeedFilterSettings.maximumViews to "MAXIMUM_VIEWS",
        FeedFilterSettings.minimumLikes to "MINIMUM_LIKES",
        FeedFilterSettings.maximumLikes to "MAXIMUM_LIKES",
        FeedFilterSettings.maximumAgeDays to "MAXIMUM_AGE_DAYS",
        FeedFilterSettings.minimumLengthSeconds to "MINIMUM_LENGTH_SECONDS",
        FeedFilterSettings.maximumLengthSeconds to "MAXIMUM_LENGTH_SECONDS",
    )

val filterFeed =
    patch(TikTokPatchStrings.filterFeed) {
        description(TikTokPatchStrings.filterFeedDescription)
        compatibleWith(TIKTOK)
        dependsOn(feedFilter)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Feed,
                TikTokStrings.sectionFeedFilters,
                *LIMITS.keys.toTypedArray(),
            ),
        )

        execute {
            LIMITS.forEach { (setting, limit) -> limitPosts(setting, limit) }
        }
    }
