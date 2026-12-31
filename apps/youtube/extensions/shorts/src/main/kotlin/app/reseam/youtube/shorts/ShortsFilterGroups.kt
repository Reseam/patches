// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.shorts

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.FilterGroup.ByteArrayFilterGroup
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.LithoComponent
import app.reseam.youtube.litho.TreeFact
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.navigation.NavigationBar
import app.reseam.youtube.player.EngagementPanel
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.AdsSettings
import app.reseam.youtube.settings.ShortsSettings

private val LithoComponent.isPlayerOverlay: Boolean
    get() = playerOverlayPrefixes.any(path::startsWith)

// A carousel's labels are separate pills, each ending at its button.
private val LithoComponent.isCarouselPill: Boolean
    get() = endsAt("button.e")

private val SHORTS_CARDS = listOf("compact_video", "video_lockup_with_attachment", "video_card", "lockup")

private val feedSettings =
    listOf(
        ShortsSettings.hideShortsHome,
        ShortsSettings.hideShortsSubscriptions,
        ShortsSettings.hideShortsChannel,
        ShortsSettings.hideShortsSearch,
        ShortsSettings.hideShortsVideoDescription,
        ShortsSettings.hideShortsRelatedVideos,
    )

private val playerOverlayPrefixes =
    listOf("reel_channel_bar.e", "reel_metapanel.e", "reel_player_overlay.e")

internal class ShortsFilterGroups {
    private val channelHeaderBuffer =
        ByteArrayFilterGroup(ShortsSettings.hideShortsChannel, "Shorts")
    private val firstFrameThumbnail = ByteArrayFilterGroup(null, "/frame0.jpg")
    private val shortsShelfHeader = ByteArrayFilterGroup(null, "ic_youtube_shorts")
    private val useSoundBuffer = ByteArrayFilterGroup(null, "yt_outline_camera_")

    // Search results send a Shorts grid's title as a separate header without the Shorts icon; no other
    // result there has a separate header.
    private fun isShortsShelfHeader(header: LithoComponent): Boolean =
        shortsShelfHeader.check(header.elementBuffer).isFiltered ||
            (NavigationBar.isSearchBarActive && !PlayerType.current.isMaximizedOrFullscreen)

    // A channel's Shorts shelf header has the title without the Shorts icon of feed shelves; search result titles
    // can name Shorts too.
    private fun isChannelShortsShelfHeader(header: LithoComponent): Boolean =
        header.isTreeRoot &&
            channelHeaderBuffer.check(header.elementBuffer).isFiltered &&
            !shortsShelfHeader.check(header.elementBuffer).isFiltered &&
            !NavigationBar.isSearchBarActive &&
            !PlayerType.current.isMaximizedOrFullscreen

    // A Short's card opens the Shorts player with its first frame as the placeholder. A video's card gains a
    // first-frame watch command too, in the comments teaser added during inline playback.
    private fun opensShortsPlayer(message: ByteArray): Boolean {
        if (!firstFrameThumbnail.check(message).isFiltered) return false
        val fields = try {
            Proto.fields(message)
        } catch (_: IllegalArgumentException) {
            return false
        }
        return fields.any { field ->
            val value = field.bytes
            field.wireType == Proto.WIRE_LENGTH && value != null &&
                (field.number == Endpoints.REEL_WATCH && firstFrameThumbnail.check(value).isFiltered ||
                    opensShortsPlayer(value))
        }
    }

    // Every component of a card is hidden with it, since a hidden card alone comes back when the feed is laid out
    // again. A card that is its own tree shares that tree with its components, so it is read once.
    private val cardIsShort = TreeFact { tree -> Card.of(tree)?.tap(tree)?.isShort == true }

    private fun cardOpensShortsPlayer(component: LithoComponent): Boolean {
        if (SHORTS_CARDS.none { component.identifier.startsWith("$it.e") }) return opensShortsPlayer(component.elementBuffer)
        return cardIsShort[component.buffer]
    }

    val identifierGroups =
        arrayOf(
            FilterRule(null, "shorts_shelf", "inline_shorts", "shorts_grid", "shorts_video_cell") {
                hidesShortsAround(it)
            },
            FilterRule(ShortsSettings.hideShortsChannel, "shorts_pivot_item"),
            FilterRule(null, "shelf_header.e") {
                it.index == 0 &&
                    (isChannelShortsShelfHeader(it) || isShortsShelfHeader(it) && hidesShortsAround(it))
            },
        )

    val pathGroups =
        arrayOf(
            FilterRule(null, *SHORTS_CARDS.map { "$it.e" }.toTypedArray()) {
                hidesShortsAround(it) && cardOpensShortsPlayer(it)
            },
            FilterRule(ShortsSettings.hideShortsJoinButton, "sponsor_button") {
                it.isPlayerOverlay
            },
            FilterRule(ShortsSettings.hideShortsSubscribeButton, "subscribe_button") {
                it.isPlayerOverlay
            },
            FilterRule(
                AdsSettings.hidePaidPromotionLabel,
                "reel_player_disclosure.e",
                "shorts_disclosures.e",
            ) {
                it.isPlayerOverlay
            },
            FilterRule(null, "suggested_action.e") { hidesSuggestedAction(it.elementBuffer) },
            FilterRule(ShortsSettings.hideShortsPausedOverlayButtons, "shorts_paused_state"),
            FilterRule(ShortsSettings.hideShortsChannelBar, "reel_channel_bar.e"),
            FilterRule(ShortsSettings.hideShortsInfoPanel, "shorts_info_panel_overview"),
            FilterRule(ShortsSettings.hideShortsPreviewComment, "participation_bar.e"),
            FilterRule(ShortsSettings.hideShortsAutoDubbedLabel, "badge.e") { it.isPlayerOverlay },
            FilterRule(ShortsSettings.hideShortsFullVideoLinkLabel, "reel_multi_format_link"),
            FilterRule(ShortsSettings.hideShortsVideoTitle, "shorts_video_title_item"),
            FilterRule(ShortsSettings.hideShortsUseSoundButton, "floating_action_button.e") {
                useSoundBuffer.check(it.elementBuffer).isFiltered
            },
            FilterRule(ShortsSettings.hideShortsSoundButton, "reel_pivot_button"),
            FilterRule(ShortsSettings.hideShortsStickers, "stickers_layer.e"),
            FilterRule(ShortsSettings.hideShortsTaggedProducts, "product_sticker.e"),
            FilterRule(null, "reel_carousel.e") { it.isCarouselPill && hidesCarouselPill(it.elementBuffer) },
            FilterRule(ShortsSettings.hideShortsSoundMetadataLabel, "reel_sound_metadata"),
            FilterRule(ShortsSettings.hideShortsLikeFountain, "like_fountain.e"),
            FilterRule(
                ShortsSettings.hideShortsLikeButton,
                "shorts_like_button.e",
                "reel_like_button.e",
                "reel_like_toggled_button.e",
            ),
            FilterRule(
                ShortsSettings.hideShortsDislikeButton,
                "shorts_dislike_button.e",
                "reel_dislike_button.e",
                "reel_dislike_toggled_button.e",
            ),
            // The action bar's buttons share one component and keep their positions only while every button
            // shows; accessibility names each one.
            FilterRule(ShortsSettings.hideShortsCommentsButton, "reel_action_button.e") {
                it.accessibility.contains(COMMENTS_BUTTON_ID)
            },
            FilterRule(ShortsSettings.hideShortsShareButton, "reel_action_button.e") {
                it.accessibility.contains(SHARE_BUTTON_ID)
            },
            FilterRule(ShortsSettings.hideShortsRemixButton, "reel_action_button.e") {
                it.accessibility.contains(REMIX_BUTTON_ID)
            },
            FilterRule(ShortsSettings.hideShortsAskButton, "reel_action_button.e") { opensAskPanel(it.elementBuffer) },
            FilterRule(ShortsSettings.hideShortsSaveButton, "reel_save_button.e"),
        )
}

private fun hidesShortsAround(component: LithoComponent): Boolean {
    if (feedSettings.none { it.value }) return false
    component.originPage?.let { return hidesShortsOn(it) }
    if (PlayerType.current.isMaximizedOrFullscreen) {
        val descriptionOpen = EngagementPanel.openPanelId == "video-description-ep-identifier"
        return (if (descriptionOpen) ShortsSettings.hideShortsVideoDescription else ShortsSettings.hideShortsRelatedVideos).value
    }
    if (NavigationBar.isSearchBarActive) return ShortsSettings.hideShortsSearch.value
    return hidesShortsOn(BrowsePage.id ?: NavigationBar.NavigationButton.selectedNavigationButton?.page ?: BrowsePage.HOME)
}

private fun hidesShortsOn(page: String): Boolean =
    when {
        page == BrowsePage.SUBSCRIPTIONS -> ShortsSettings.hideShortsSubscriptions.value
        page.startsWith(BrowsePage.CHANNEL_PREFIX) -> ShortsSettings.hideShortsChannel.value
        BrowsePage.isOwnList(page) -> false
        else -> ShortsSettings.hideShortsHome.value
    }
