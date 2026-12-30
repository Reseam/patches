// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import app.reseam.youtube.controls.SheetChoice
import app.reseam.youtube.controls.sheetChoice
import app.reseam.youtube.controls.showChoiceSheet
import app.reseam.youtube.core.dp
import app.reseam.youtube.core.showToast
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.sponsorblock.common.Segment
import app.reseam.youtube.sponsorblock.common.executeSponsorBlockRequest
import app.reseam.youtube.sponsorblock.common.requestSponsorBlock

internal fun showSponsorBlockSegments(context: Context) {
    val segments = SponsorBlockSession.segments
    val labels =
        segments
            .map {
                YouTubeStrings.sponsorblockSegmentLabel(
                    it.category.title,
                    formatSponsorBlockDuration(it.start / 1000),
                    formatSponsorBlockDuration(it.end / 1000),
                )
            }
    if (labels.isEmpty()) {
        showToast(YouTubeStrings.sponsorblockNoSegments)
        return
    }
    showChoiceSheet(
        context,
        YouTubeStrings.sponsorblockSegments,
        segments.zip(labels) { segment, label ->
            SheetChoice(label, colorDot(segment.category.color)) { showSegmentActions(context, segment, label) }
        },
    )
}

private fun showSegmentActions(context: Context, segment: Segment, title: String) =
    showChoiceSheet(
        context,
        title,
        listOf(
            sheetChoice(context, YouTubeStrings.sponsorblockJumpToStart, "yt_outline_play_arrow_black_24") {
                SponsorBlockSkips.undo(segment, segment.start)
            },
            sheetChoice(context, YouTubeStrings.sponsorblockUpvote, "yt_outline_thumb_up_black_24") { vote(segment, "type" to "1") },
            sheetChoice(context, YouTubeStrings.sponsorblockDownvote, "yt_outline_thumb_down_black_24") { vote(segment, "type" to "0") },
            sheetChoice(context, YouTubeStrings.sponsorblockChangeCategory, "yt_outline_pencil_black_24") {
                chooseSponsorBlockCategory(context) { vote(segment, "category" to it.key) }
            },
        ),
    )

private fun vote(segment: Segment, query: Pair<String, String>) {
    executeSponsorBlockRequest {
        try {
            requestSponsorBlock(
                "POST",
                "/api/voteOnSponsorTime",
                "userID" to sponsorBlockUserId(),
                "UUID" to segment.uuid,
                query,
            )
            showToast(YouTubeStrings.sponsorblockVoteSubmitted)
        } catch (error: Exception) {
            showToast(YouTubeStrings.sponsorblockVoteFailed(error.message.toString()))
        }
    }
}

internal fun chooseSponsorBlockCategory(context: Context, callback: (Segment.Category) -> Unit) =
    showChoiceSheet(
        context,
        YouTubeStrings.sponsorblockCategory,
        Segment.Category.entries.map { SheetChoice(it.title, colorDot(it.color)) { callback(it) } },
    )

private fun colorDot(color: Int): Drawable =
    GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setSize(dp(24f), dp(24f))
    }
