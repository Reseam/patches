// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.shorts

import app.reseam.youtube.litho.FilterGroup.ByteArrayFilterGroup
import app.reseam.youtube.litho.FilterGroupList.ByteArrayFilterGroupList
import app.reseam.youtube.settings.ShortsSettings

internal const val COMMENTS_BUTTON_ID = "id.reel_comment_button"
internal const val SHARE_BUTTON_ID = "id.reel_share_button"
internal const val REMIX_BUTTON_ID = "id.reel_remix_button"

// Ask buttons name the chat panel they open.
private val askPanel = ByteArrayFilterGroup(null, "youchat", "you-chat")
private val reelCarouselBuffer =
    ByteArrayFilterGroupList().apply {
        addAll(
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsAiButton,
                "yt_outline_info_circle",
                "yt_outline_experimental_info_circle",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsSoundMetadataLabel,
                "yt_outline_audio",
                "yt_outline_experimental_audio",
            ),
        )
    }
private val suggestedActionsBuffer =
    ByteArrayFilterGroupList().apply {
        addAll(
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsPreviewComment,
                "shorts-comments-panel",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsShopButton,
                "yt_outline_bag_",
                "yt_outline_experimental_bag_",
            ),
            ByteArrayFilterGroup(ShortsSettings.hideShortsTaggedProducts, "PAproduct_listZ"),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsLocationLabel,
                "yt_outline_location_point_",
                "yt_outline_experimental_location_point_",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsSaveSoundButton,
                "yt_outline_bookmark_",
                "yt_outline_experimental_bookmark_",
                "yt_outline_list_add_",
                "yt_outline_experimental_list_add_",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsSearchSuggestions,
                "yt_outline_search_",
                "yt_outline_experimental_search_",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsSuperThanksButton,
                "yt_outline_dollar_sign_heart_",
                "yt_outline_experimental_dollar_sign_heart_",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsUseTemplateButton,
                "yt_outline_template_add_",
                "yt_outline_experimental_template_add_",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsUpcomingButton,
                "yt_outline_bell_",
                "yt_outline_experimental_bell_",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsEffectButton,
                "/arcade/effects/icons/",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsGreenScreenButton,
                "greenscreen_temp",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsNewPostsButton,
                "yt_outline_box_pencil",
                "yt_outline_experimental_box_pencil",
            ),
            ByteArrayFilterGroup(
                ShortsSettings.hideShortsHashtagButton,
                "yt_outline_hashtag_",
                "yt_outline_experimental_hashtag_",
            ),
        )
    }

internal fun hidesSuggestedAction(action: ByteArray): Boolean =
    suggestedActionsBuffer.all { group -> group.isEnabled } || suggestedActionsBuffer.check(action).isFiltered

internal fun hidesCarouselPill(pill: ByteArray): Boolean = reelCarouselBuffer.check(pill).isFiltered

internal fun opensAskPanel(button: ByteArray): Boolean = askPanel.check(button).isFiltered
