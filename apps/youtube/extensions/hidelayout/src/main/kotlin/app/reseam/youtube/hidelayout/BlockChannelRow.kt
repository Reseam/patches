// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.navigation.CardMenu
import app.reseam.youtube.navigation.MenuRow
import app.reseam.youtube.navigation.MenuRows
import app.reseam.youtube.navigation.findChannel
import app.reseam.youtube.settings.FilterSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val ICON_BLOCK = 399L

@Export
class BlockChannelRow : MenuRows() {
    override fun rowsFor(menu: CardMenu): List<MenuRow> =
        if (FilterSettings.blockChannelMenuItem.value) listOfNotNull(rowFor(menu)) else emptyList()

    private fun rowFor(menu: CardMenu): MenuRow? {
        val videoId = menu.videoId
        // A channel's page can list videos of others, so only its own menus and a blocked channel's go by the page.
        val channelId = menu.channelId ?: BrowsePage.channelId?.takeIf { videoId == null || it in BlockedChannels }
        return when {
            channelId != null -> MenuRow(blockingTitle(channelId), ICON_BLOCK) { switchBlocking(channelId) }
            videoId != null -> MenuRow(YouTubeStrings.blockChannel, ICON_BLOCK) { findChannel(videoId) { blockChannel(it) } }
            else -> null
        }
    }
}
