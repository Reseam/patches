// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.FilterGroup.ByteArrayFilterGroup
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.CommentsSettings

@Export
class CommentsFilter : Filter() {
    private val aiSummaryIcon = ByteArrayFilterGroup(null, "yt_fill_spark_")
    private val quickEmoji = ByteArrayFilterGroup(null, "id.comment.quick_emoji.button")
    private val composerControls = ByteArrayFilterGroup(null, "composer_input", "composer_timestamp_button")

    init {
        addPathCallbacks(
            FilterRule(
                CommentsSettings.hideCommentsChannelGuidelines,
                "channel_guidelines_entry_banner",
            ),
            FilterRule(CommentsSettings.hideCommentsAiChatSummary, "live_chat_summary_banner.e"),
            FilterRule(CommentsSettings.hideCommentsAiSummary, "chip_bar.e") {
                PlayerType.current.isMaximizedOrFullscreen &&
                    aiSummaryIcon.check(it.buffer).isFiltered
            },
            FilterRule(
                CommentsSettings.hideCommentsByMembersHeader,
                "sponsorships_comments_header.e",
                "sponsorships_comments_footer.e",
            ),
            FilterRule(null, "video_metadata_carousel", "_comments") {
                if (it.path.startsWith("video_lockup_with_attachment.e")) {
                    CommentsSettings.hideCommentsSectionInHomeFeed.value
                } else {
                    CommentsSettings.hideCommentsSection.value
                }
            },
            FilterRule(CommentsSettings.hideCommentsCommunityGuidelines, "community_guidelines"),
            FilterRule(
                CommentsSettings.hideCommentsCreateAShortButton,
                "composer_short_creation_button.e",
            ),
            FilterRule(
                CommentsSettings.hideCommentsEmojiAndTimestampButtons,
                "composer_timestamp_button.e",
            ),
            // Only the quick emoji row holds emoji buttons without the input; its parents hold both.
            FilterRule(CommentsSettings.hideCommentsEmojiAndTimestampButtons, "comment_composer.e") {
                quickEmoji.check(it.elementBuffer).isFiltered &&
                    !composerControls.check(it.elementBuffer).isFiltered
            },
            FilterRule(
                CommentsSettings.hideCommentsPreviewComment,
                "|carousel_item",
                "comments_entry_point_teaser",
                "comments_entry_point_simplebox",
            ),
            FilterRule(CommentsSettings.hideCommentsThanksButton, "super_thanks_button.e"),
        )
        addTreeRewrite("video_metadata_carousel", ::withoutHiddenPages)
        addTreeRewrite("chip_bar", ::withoutTopics)
    }
}

// The comments card below a video lists a header (field 1) and a page (field 2) for each of its
// pages; both carry the page's kind.
private val CAROUSEL_PAGES = listOf(1, 168777401, 5, 408379376, 1)
private const val HEADER = 1
private const val HEADER_KIND = 7
private const val PAGE = 2
private const val PAGE_KIND = 15
private const val KIND_ASK = 3L
private const val KIND_HYPE = 11L
private const val KIND_COMMUNITY = 21L
private const val KIND_MEMBERSHIP = 24L

private fun withoutHiddenPages(tree: ByteArray): ByteArray {
    val hidden = buildSet {
        if (CommentsSettings.hideCommentsAskTeaser.value) add(KIND_ASK)
        if (CommentsSettings.hideCommentsHypeTeaser.value) add(KIND_HYPE)
        if (CommentsSettings.hideCommentsCommunityTeaser.value) add(KIND_COMMUNITY)
        if (CommentsSettings.hideCommentsMembershipTeaser.value) add(KIND_MEMBERSHIP)
    }
    if (hidden.isEmpty()) return tree
    return ProtoTree.rewriteAt(tree, CAROUSEL_PAGES) { pages ->
        Proto.rewriteLength(pages) { number, entry ->
            val kind = when (number) {
                HEADER -> Proto.number(entry, HEADER_KIND, 0)
                PAGE -> Proto.number(entry, PAGE_KIND, 0)
                else -> return@rewriteLength entry
            }
            entry.takeUnless { kind in hidden }
        }
    }
}

private const val CHIP_BAR = 400159923
private const val CHIPS = 5
// Every chip that sorts comments says how. Topics names the video instead.
private val COMMENTS_FORM = listOf(2, 303917309, 1, 304456058)
private const val SORTING = 1

private fun withoutTopics(tree: ByteArray): ByteArray {
    if (!CommentsSettings.hideCommentsTopics.value) return tree
    return ProtoTree.rewriteDeep(tree) { number, value ->
        if (number != CHIP_BAR) return@rewriteDeep null
        ProtoTree.rewriteAt(value, listOf(CHIPS)) { chips -> Proto.rewriteLength(chips) { _, chip -> chip.takeUnless(::isTopics) } }
    }
}

private fun isTopics(chip: ByteArray): Boolean = ProtoTree.bytesAt(chip, COMMENTS_FORM)?.let { Proto.bytes(it, SORTING) == null } == true
