// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.shorts

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.litho.FilterGroup.ByteArrayFilterGroup
import app.reseam.youtube.litho.FilterGroupList.ByteArrayFilterGroupList
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.LithoComponent
import app.reseam.youtube.navigation.NavigationBar
import app.reseam.youtube.player.EngagementPanel
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.AdsSettings
import app.reseam.youtube.settings.ShortsSettings
import java.util.WeakHashMap

private val LithoComponent.isPlayerOverlay: Boolean
    get() = playerOverlayPrefixes.any(path::startsWith)

// A carousel's labels are separate pills, each ending at its button.
private val LithoComponent.isCarouselPill: Boolean
    get() = endsAt("button.e")

// A tree's parts share its identifier; only the root's element holds the whole tree.
private val LithoComponent.isTreeRoot: Boolean
    get() = path.indexOf(".e", identifier.length) < 0

// The accessibility identifiers of the action bar's buttons.
internal const val COMMENTS_BUTTON = "id.reel_comment_button"
internal const val SHARE_BUTTON = "id.reel_share_button"
internal const val REMIX_BUTTON = "id.reel_remix_button"

private val SHORTS_CARDS = listOf("compact_video", "video_lockup_with_attachment", "video_card")

private val cardDecisions = WeakHashMap<ByteArray, Boolean>()

private val playerOverlayPrefixes =
    listOf("reel_channel_bar.e", "reel_metapanel.e", "reel_player_overlay.e")

internal class ShortsFilterGroups {
    private val channelHeaderBuffer =
        ByteArrayFilterGroup(ShortsSettings.hideShortsChannel, "Shorts")
    private val firstFrameThumbnail = ByteArrayFilterGroup(null, "/frame0.jpg")
    private val shortsShelfHeader = ByteArrayFilterGroup(null, "ic_youtube_shorts")
    private val useSoundBuffer = ByteArrayFilterGroup(null, "yt_outline_camera_")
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

    fun hidesSuggestedAction(action: ByteArray): Boolean =
        suggestedActionsBuffer.all { group -> group.isEnabled } || suggestedActionsBuffer.check(action).isFiltered

    fun hidesCarouselPill(pill: ByteArray): Boolean = reelCarouselBuffer.check(pill).isFiltered

    fun opensAskPanel(button: ByteArray): Boolean = askPanel.check(button).isFiltered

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
    private fun cardOpensShortsPlayer(component: LithoComponent): Boolean {
        if (SHORTS_CARDS.none { component.identifier.startsWith("$it.e") }) return opensShortsPlayer(component.elementBuffer)
        val tree = component.buffer
        return synchronized(cardDecisions) { cardDecisions[tree] }
            ?: opensShortsPlayer(tree).also { synchronized(cardDecisions) { cardDecisions[tree] = it } }
    }

    val identifierGroups =
        arrayOf(
            FilterRule(null, "shorts_shelf", "inline_shorts", "shorts_grid", "shorts_video_cell") {
                shouldHideShortsFeedItems()
            },
            FilterRule(ShortsSettings.hideShortsChannel, "shorts_pivot_item"),
            FilterRule(null, "shelf_header.e") {
                it.index == 0 &&
                    (isChannelShortsShelfHeader(it) || isShortsShelfHeader(it) && shouldHideShortsFeedItems())
            },
        )

    val pathGroups =
        arrayOf(
            FilterRule(null, *SHORTS_CARDS.map { "$it.e" }.toTypedArray()) {
                shouldHideShortsFeedItems() && cardOpensShortsPlayer(it)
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
                it.accessibility.contains(COMMENTS_BUTTON)
            },
            FilterRule(ShortsSettings.hideShortsShareButton, "reel_action_button.e") {
                it.accessibility.contains(SHARE_BUTTON)
            },
            FilterRule(ShortsSettings.hideShortsRemixButton, "reel_action_button.e") {
                it.accessibility.contains(REMIX_BUTTON)
            },
            FilterRule(ShortsSettings.hideShortsAskButton, "reel_action_button.e") { opensAskPanel(it.elementBuffer) },
            FilterRule(ShortsSettings.hideShortsSaveButton, "reel_save_button.e"),
        )
}

internal fun shouldHideShortsFeedItems(): Boolean {
    val hideHome = ShortsSettings.hideShortsHome.value
    val hideSubscriptions = ShortsSettings.hideShortsSubscriptions.value
    val hideSearch = ShortsSettings.hideShortsSearch.value
    val hideDescription = ShortsSettings.hideShortsVideoDescription.value
    val hideRelated = ShortsSettings.hideShortsRelatedVideos.value
    if (!hideHome && !hideSubscriptions && !hideSearch && !hideDescription && !hideRelated) return false
    if (PlayerType.current.isMaximizedOrFullscreen) {
        val descriptionOpen = EngagementPanel.openPanelId == "video-description-ep-identifier"
        return if (descriptionOpen) hideDescription else hideRelated
    }
    if (NavigationBar.isSearchBarActive) return hideSearch
    if (!hideHome && !hideSubscriptions) return false
    return when (NavigationBar.NavigationButton.selectedNavigationButton) {
        NavigationBar.NavigationButton.SUBSCRIPTIONS -> hideSubscriptions
        // The watch history and playlists are the user's own lists.
        NavigationBar.NavigationButton.LIBRARY -> false
        else -> hideHome
    }
}
