// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.youtube.litho.CardFacts
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.LithoComponent
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.navigation.NavigationBar
import app.reseam.youtube.player.PlayerType

private val cardNames =
    arrayOf(
        "home_video_with_context.e",
        "search_video_with_context.e",
        "video_with_context.e",
        "related_video_with_context.e",
        "video_lockup_with_attachment.e",
        "lockup.e",
        "compact_video.e",
        "inline_shorts",
        "shorts_video_cell",
        "shorts_pivot_item.e",
    )

/** A video, channel or Shorts card at the top of a feed or search result. */
internal val rootCards = FilterRule(null, *cardNames) { it.index == 0 }

/** Whether the card's own template draws the component. A template nested in it can be drawn again on its own, with another card's tree. */
internal val LithoComponent.isCardPart: Boolean
    get() = index == 0 && path.split('|').last { '.' in it } == identifier.substringBefore('|')

internal val singleCards = arrayOf(*cardNames, "video_card.e")

internal val recommendations = arrayOf(*singleCards, "compact_channel.e", "brand_video_shelf.e", *communityPosts)

/** The browse id of the page on screen, null in search and beside a video. */
internal val shownPage: String?
    get() = BrowsePage.id.takeUnless { NavigationBar.isSearchBarActive || PlayerType.current.isMaximizedOrFullscreen }

private fun pageOf(tree: ByteArray): String? = CardFacts.originPage[tree] ?: shownPage

internal fun isRecommended(tree: ByteArray): Boolean = pageOf(tree)?.let(BrowsePage::isFeed) ?: true
