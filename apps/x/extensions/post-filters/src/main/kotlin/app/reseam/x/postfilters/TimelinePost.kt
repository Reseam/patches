// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.bundle.objects
import org.json.JSONObject

internal class TimelineAccount(private val user: JSONObject) {
    val id: String get() = user.optString("rest_id")

    val isFollowed: Boolean
        get() = user.optJSONObject("relationship_perspectives")?.optBoolean("following") == true

    /** A check mark bought with Premium. Organizations and governments have a verified type. */
    val hasPaidCheckMark: Boolean
        get() = user.optJSONObject("verification")
            ?.let { it.optBoolean("is_blue_verified") && it.isNull("verified_type") } == true

    /** An account whose profile X puts behind a warning. */
    val isSensitive: Boolean
        get() = user.optJSONObject("legacy")?.optString("profile_interstitial_type") == SENSITIVE_PROFILE

    companion object {
        const val SENSITIVE_PROFILE = "sensitive_media"
    }
}

/** A post as a timeline shows it, from its GraphQL [result]. */
internal class TimelinePost(private val result: JSONObject) {
    /** A post with visibility results is wrapped, under `tweet`. */
    private val post: JSONObject = result.optJSONObject("tweet") ?: result
    private val details: JSONObject? get() = post.optJSONObject("details")

    val id: String get() = post.optString("rest_id")

    val repliesTo: String?
        get() = post.optJSONObject("reply_to_results")?.optString("rest_id")?.takeIf(String::isNotEmpty)

    val author: TimelineAccount?
        get() = post.optJSONObject("core")?.optJSONObject("user_results")?.optJSONObject("result")?.let(::TimelineAccount)

    val texts: List<String>
        get() = listOfNotNull(noteText ?: details?.optString("full_text")) + mediaDescriptions

    private val noteText: String?
        get() = post.optJSONObject("note_tweet")?.optJSONObject("note_tweet_results")?.optJSONObject("result")?.optString("text")

    private val media: List<JSONObject>
        get() = post.optJSONArray("media_entities")?.objects().orEmpty().mapNotNull {
            it.optJSONObject("media_results")?.optJSONObject("result")?.optJSONObject("media_info")
        }

    private val mediaDescriptions: List<String> get() = media.map { it.optString("alt_text") }

    val mediaTypes: List<String> get() = media.map { it.optString("__typename") }

    val isInOwnThread: Boolean get() = post.optJSONObject("self_thread_metadata") != null

    /** A repost shows the post it reposts. */
    val shown: TimelinePost
        get() = post.optJSONObject("legacy")?.optJSONObject("repostedStatusResults")?.optJSONObject("result")?.let(::TimelinePost) ?: this

    val quoted: TimelinePost?
        get() = post.optJSONObject("quotedPostResults")?.optJSONObject("result")?.let(::TimelinePost)

    /** Media X blurs, or a post its author marked. */
    val isSensitive: Boolean
        get() = result.optJSONObject("media_visibility_results")?.has("blurred_image_interstitial") == true ||
            post.optJSONObject("legacy")?.optBoolean("possibly_sensitive") == true

    val hasAiMedia: Boolean
        get() = post.optJSONObject("content_disclosure")?.optJSONObject("ai_generated_disclosure")
            ?.optBoolean("has_ai_generated_media") == true
}
