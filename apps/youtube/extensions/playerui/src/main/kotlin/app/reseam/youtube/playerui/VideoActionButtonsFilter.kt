// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.playerui

import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.FilterGroup.ByteArrayFilterGroup
import app.reseam.youtube.litho.FilterGroup.StringFilterGroup
import app.reseam.youtube.litho.FilterGroupList.ByteArrayFilterGroupList
import app.reseam.youtube.litho.FilterGroupList.StringFilterGroupList
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.settings.PlayerOverlaySettings

@Export
class VideoActionButtonsFilter : Filter() {
    private val accessibilityGroups =
        StringFilterGroupList().apply {
            addAll(
                StringFilterGroup(PlayerOverlaySettings.hideShareButton, "id.video.share.button"),
                StringFilterGroup(PlayerOverlaySettings.hideRemixButton, "id.video.remix.button"),
            )
        }

    private val askButton = ByteArrayFilterGroup(null, "you-chat-entrypoint-button")

    private val moreActionsButton = iconButton(PlayerOverlaySettings.hideMoreActionsButton, "overflow_horizontal")

    private val iconButtons =
        ByteArrayFilterGroupList().apply {
            addAll(
                iconButton(PlayerOverlaySettings.hideClipButton, "scissors"),
                iconButton(PlayerOverlaySettings.hideThanksButton, "dollar_sign_heart"),
                iconButton(PlayerOverlaySettings.hideShopButton, "bag"),
                iconButton(PlayerOverlaySettings.hideHypeButton, "hype", "star_shooting"),
                iconButton(PlayerOverlaySettings.hidePromoteButton, "megaphone"),
                iconButton(PlayerOverlaySettings.hideStopAdsButton, "circle_slash", "slash_circle_left"),
                iconButton(PlayerOverlaySettings.hideReportButton, "flag"),
                moreActionsButton,
            )
        }

    init {
        addIdentifierCallbacks(
            FilterRule(null, "video_action_bar.e") {
                pathCallbacks.all { it.isEnabled } &&
                    accessibilityGroups.all { it.isEnabled } &&
                    iconButtons.all { it.isEnabled }
            }
        )
        // YouTube serves both separate like and dislike controls and a combined segmented one.
        addPathCallbacks(
            FilterRule(PlayerOverlaySettings.disableLikeSubscribeGlow, "animated_button_border.e") {
                isActionBar(it.path) || it.path.startsWith("compact_channel_bar.e")
            },
            FilterRule(
                PlayerOverlaySettings.hideLikeDislikeButton,
                "|like_button_with_vm_input.e",
                "|dislike_button_vm.e",
                "|segmented_like_dislike_button.e",
            ),
            FilterRule(PlayerOverlaySettings.hideDownloadButton, "|download_button.e"),
            FilterRule(PlayerOverlaySettings.hideSaveButton, "|save_to_playlist_button"),
            FilterRule(null, "|ContainerType|button.e") {
                isActionBar(it.path) && accessibilityGroups.check(it.accessibility).isFiltered
            },
            FilterRule(PlayerOverlaySettings.hideAskButton, "|ContainerType|button.e") {
                isActionBar(it.path) && askButton.check(it.elementBuffer).isFiltered
            },
            FilterRule(null, "|ContainerType|button.e") {
                isActionBar(it.path) && iconButtons.check(it.elementBuffer).isFiltered
            },
            // More actions can be a container that holds its menu, icons included, instead of a button.
            FilterRule(PlayerOverlaySettings.hideMoreActionsButton, "video_action_button_with_vm_input.e") {
                isActionBar(it.path) && moreActionsButton.check(it.elementBuffer).isFiltered
            },
            FilterRule(PlayerOverlaySettings.hideMoreActionsButton, "|overflow_menu_button.e") { isActionBar(it.path) },
        )
    }
}

private fun isActionBar(path: String): Boolean = actionBarPrefixes.any(path::startsWith)

// The fullscreen player repeats some of the buttons in its quick actions.
private val actionBarPrefixes = listOf("video_action_bar.e", "compactify_video_action_bar.e", "quick_actions.e")

// A button's icon comes in the legacy or the experimental style, depending on the server.
private fun iconButton(setting: ToggleValue, vararg icons: String) =
    ByteArrayFilterGroup(
        setting,
        *icons.flatMap { listOf("yt_outline_${it}_black", "yt_outline_experimental_${it}_black") }.toTypedArray(),
    )
