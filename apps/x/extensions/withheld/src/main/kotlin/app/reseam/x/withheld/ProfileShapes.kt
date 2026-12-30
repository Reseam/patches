// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.withheld

import app.reseam.bundle.jsonObject
import org.json.JSONObject

internal object ProfileShapes {
    private val RELATIONSHIPS =
        listOf(
            "blocked_by",
            "blocking",
            "dm_blocked_by",
            "dm_blocking",
            "followed_by",
            "following",
            "live_following",
            "muted_by",
            "muting",
        )

    // A withheld profile arrives with its name, avatar, banner and bio blanked; the rest of the
    // object, including the viewer's relationship to the account, stays as X sent it. The app hides the
    // tabs of a profile whose withheld_scope comes without countries.
    fun restoreProfile(user: JSONObject, author: FxAuthor) {
        user.optJSONObject("core")?.put("name", author.name)
        user.optJSONObject("legacy")?.apply { remove("withheld_scope"); remove("withheld_in_countries") }
        profile(author).forEach { (key, value) -> user.put(key, value) }
    }

    fun userResults(author: FxAuthor): JSONObject = jsonObject("rest_id" to author.id, "result" to user(author))

    private fun user(author: FxAuthor): JSONObject =
        jsonObject(
            "__typename" to "User",
            "rest_id" to author.id,
            "id" to relayId("User", author.id),
            "core" to jsonObject(
                "name" to author.name,
                "screen_name" to author.screenName,
                "created_at_ms" to author.joinedMs,
            ),
            "relationship_counts" to jsonObject("followers" to author.followers, "following" to author.following),
            "tweet_counts" to jsonObject("tweets" to author.posts),
            "verification" to verification(author.verification),
            "privacy" to flags(listOf("protected", "suspended")),
            "legacy" to jsonObject("profile_interstitial_type" to "", "want_retweets" to false),
            "dm_permissions" to flags(listOf("can_dm")),
            "media_permissions" to flags(listOf("can_media_tag")),
            "relationship_perspectives" to flags(RELATIONSHIPS),
            "follow_request_sent" to false,
            "profile_image_shape" to "Circle",
            *profile(author).toTypedArray(),
        )

    private fun profile(author: FxAuthor): List<Pair<String, JSONObject>> =
        listOf(
            "avatar" to jsonObject("image_url" to author.avatarUrl),
            "banner" to jsonObject("image_url" to author.bannerUrl),
            "profile_bio" to jsonObject(
                "description" to author.description,
                "entities" to jsonObject("description" to jsonObject()),
            ),
            "location" to jsonObject("location" to author.location),
        )

    private fun verification(verification: Verification): JSONObject =
        jsonObject(
            "is_blue_verified" to (verification == Verification.Blue),
            "is_verified_organization" to (verification == Verification.Business),
            "is_verified_organization_affiliate" to false,
            "verified" to false,
            "verified_type" to when (verification) {
                Verification.Business -> "Business"
                Verification.Government -> "Government"
                Verification.None, Verification.Blue -> null
            },
        )
}
