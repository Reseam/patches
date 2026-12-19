// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.feed

import app.reseam.instagram.feed.bindings.FeedUnits
import app.reseam.instagram.settings.FeedSettings
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

private val UNIT_KEYS: Map<ToggleSetting, List<String>> = mapOf(
    FeedSettings.hideSuggestedAccounts to listOf(
        "suggested_users",
        "suggested_producers_v2",
        "suggested_top_accounts",
        "suggested_close_friends",
        "rings_creator_in_feed",
    ),
    FeedSettings.hideThreadsUnits to listOf(
        "text_post_app_thread",
        "tifu_in_explore",
        "text_app_suggested_users_kickstart_unit",
        "text_app_communities_in_feed_unit",
        "text_app_discovery_topics_unit",
        "text_app_follow_bundle_unit",
        "text_app_live_chat_in_feed_unit",
        "text_app_sport_game_in_feed_unit",
        "text_app_topical_interest_unit",
        "text_app_trend_unit",
        "text_app_verticals_in_feed_unit",
    ),
    FeedSettings.hideShoppingUnits to listOf(
        "suggested_shops",
        "shopping_recommendation_unit",
        "non_sponsored_product",
    ),
    FeedSettings.hideMuseUnits to listOf("hatch_immersive_in_feed_unit", "threads_in_feed_unit_muse"),
    FeedSettings.hideSuggestedReels to listOf("clips_netego"),
)

val hideFeedUnits = patch(InstagramPatchStrings.hideFeedUnits) {
    description(InstagramPatchStrings.hideFeedUnitsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramSettingsPages.Feed,
            FeedSettings.hideSuggestedAccounts,
            FeedSettings.hideThreadsUnits,
            FeedSettings.hideShoppingUnits,
            FeedSettings.hideMuseUnits,
            FeedSettings.hideSuggestedReels,
        ),
    )

    execute {
        appEntry {
            UNIT_KEYS.forEach { (setting, keys) ->
                keys.forEach { FeedUnits.hide(string(it), string(setting.key), bool(setting.default)) }
            }
        }
        feedItemKeyHash.redirectTo(FeedUnits.keyHash)
    }
}

private val feedItemBuilder = method("feedItemBuilder") {
    strings("Unknown FeedItem Type. PLEASE FIX ASAP BECAUSE YOU ARE SENDING UNKNOWN FEED ITEM JSON TO CLIENT.")
}

// The parser switches on the hash of each key; one without a case is skipped with its value.
private val feedItemKeyHash = method("feedItemParser") {
    name("unsafeParseFromJson")
    calls(feedItemBuilder)
}.point { invokeVirtual { owner(Type.String); name("hashCode") } }
