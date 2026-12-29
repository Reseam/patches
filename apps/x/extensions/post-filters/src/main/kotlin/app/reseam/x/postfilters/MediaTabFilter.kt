// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.settings.ProfileSettings

internal val PROFILE_MEDIA_TIMELINES = listOf("UserProfileMediaTimelineQuery", "UserProfilePhotosTimelineQuery", "UserProfileVideosTimelineQuery")
private const val GIF = "ApiGif"

internal object MediaTabFilter : EntryFilter() {
    override val isEnabled: Boolean
        get() = ProfileSettings.hideMediaReplies.value || ProfileSettings.hideMediaGifs.value

    override fun appliesTo(operation: String) = operation in PROFILE_MEDIA_TIMELINES

    override fun mayHide(body: String) = "\"reply_to_results\":{" in body || "\"$GIF\"" in body

    override fun hides(post: TimelinePost) = hidesReply(post) || hidesGifs(post)

    private fun hidesReply(post: TimelinePost) =
        ProfileSettings.hideMediaReplies.value && post.repliesTo != null &&
            (ProfileSettings.hideOwnMediaReplies.value || !post.isInOwnThread)

    private fun hidesGifs(post: TimelinePost) =
        ProfileSettings.hideMediaGifs.value && post.mediaTypes.isNotEmpty() && post.mediaTypes.all { it == GIF }
}
