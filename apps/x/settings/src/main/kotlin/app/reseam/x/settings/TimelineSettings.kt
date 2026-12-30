// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object TimelineSettings : SettingsGroup(XStrings, X_KEYS) {
    val hideRecommendations by toggle(default = false, icon = Vector.lucide("user-plus"))
    val hideVideosForYou by toggle(default = false, icon = Vector.lucide("video-off"))
    val hideDiscoverMore by toggle(default = false, icon = Vector.lucide("messages-square"))
    val hideReplies by toggle(default = false, icon = Vector.lucide("message-square-off"))
    val hideSensitivePosts by toggle(default = false, icon = Vector.lucide("eye-off"))
    val hideSensitiveAccounts by toggle(default = false, icon = Vector.lucide("user-x"))
    val hideAiMediaPosts by toggle(default = false, icon = Vector.lucide("image-off"))
    val hidePaidCheckMarkPosts by toggle(default = false, icon = Vector.lucide("badge-x"))
    val hideMutedWords by toggle(default = false, icon = Vector.lucide("volume-x"))
    val readPhotoText by toggle(default = false, icon = Vector.lucide("scan-text"))
    val hideBlockedReposts by toggle(default = false, icon = Vector.lucide("ban"))
    val showPhotosAsLinks by toggle(default = false, icon = Vector.lucide("link"))
    val showRepliedPosts by toggle(default = false, icon = Vector.lucide("reply"))
    val showAccountLocation by toggle(default = false, icon = Vector.lucide("map-pin"))
    val showWithheldPosts by toggle(default = false, icon = Vector.lucide("eye"))
    val showPollResults by toggle(default = false, icon = Vector.lucide("chart-bar"))
    val hideViewCounts by toggle(default = false, icon = Vector.lucide("chart-no-axes-column"))
    val hideReplyCounts by toggle(default = false, icon = Vector.lucide("message-circle"))
    val hideRepostCounts by toggle(default = false, icon = Vector.lucide("repeat-2"))
    val hideLikeCounts by toggle(default = false, icon = Vector.lucide("heart"))
    val hideBookmarkCounts by toggle(default = false, icon = Vector.lucide("bookmark"))
    val showOpenedPostCounts by toggle(default = false, icon = Vector.lucide("eye"))
    val exactViewCounts by toggle(default = false, icon = Vector.lucide("hash"))
    val exactPostCounts by toggle(default = false, icon = Vector.lucide("hash"))
    val hideDislike by toggle(default = false, icon = Vector.lucide("thumbs-down"))
    val showViewsWithDislike by toggle(default = false, icon = Vector.lucide("chart-no-axes-column"))
    val hideShareButton by toggle(default = false, icon = Vector.lucide("share-2"))
    val copyLinkButton by toggle(default = false, icon = Vector.lucide("link"))
    val selectLinkText by toggle(default = false, icon = Vector.lucide("text-cursor-input"))
    val hideFollowButton by toggle(default = false, icon = Vector.lucide("user-plus"))
    val hideNewPostsBanner by toggle(default = false, icon = Vector.lucide("arrow-up-to-line"))
    val disableAutoRefresh by toggle(default = false, icon = Vector.lucide("refresh-cw-off"))
    val restoreTimelinePosition by toggle(default = false, icon = Vector.lucide("bookmark-check"))
    val timelineScrollbar by toggle(default = false, icon = Vector.lucide("gallery-vertical-end"))
    val hideComposeButton by toggle(default = false, icon = Vector.lucide("square-plus"))

    val defaultReplySort by
        choice(
            default = "off",
            choices =
                listOf(
                    Choice("off", XStrings.defaultReplySortOff),
                    Choice("relevance", XStrings.defaultReplySortRelevance),
                    Choice("recency", XStrings.defaultReplySortRecency),
                    Choice("likes", XStrings.defaultReplySortLikes),
                ),
            icon = Vector.lucide("arrow-down-up"),
        )
    val rememberReplySort by toggle(default = false, icon = Vector.lucide("pin"))
}
