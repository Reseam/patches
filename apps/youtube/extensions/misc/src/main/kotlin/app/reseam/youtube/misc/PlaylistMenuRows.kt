// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.navigation.CardMenu
import app.reseam.youtube.navigation.Commands
import app.reseam.youtube.navigation.MenuRow
import app.reseam.youtube.navigation.MenuRows
import app.reseam.youtube.navigation.findChannel
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val ICON_CHANNEL = 343L
private const val ICON_UP = 639L
private const val ICON_DOWN = 640L

@Export
class PlaylistMenuRows : MenuRows() {
    override fun rowsFor(menu: CardMenu): List<MenuRow> {
        if (BrowsePage.id?.startsWith(BrowsePage.PLAYLIST_PREFIX) != true) return emptyList()
        return listOfNotNull(channelRow(menu)) + moveRows(menu)
    }

    // The video's row in the list names its channel in words only.
    private fun channelRow(menu: CardMenu): MenuRow? {
        val videoId = menu.videoId?.takeIf { FeedSettings.goToChannelMenuItem.value } ?: return null
        if (menu.channelId != null) return null
        return MenuRow(YouTubeStrings.goToChannel, ICON_CHANNEL) { findChannel(videoId) { Commands.openChannel(it) } }
    }

    private fun moveRows(menu: CardMenu): List<MenuRow> {
        val row = menu.button?.takeIf { FeedSettings.moveMenuItems.value }?.let(DraggableRow::around) ?: return emptyList()
        return listOf(
            MenuRow(YouTubeStrings.moveUp, ICON_UP) { row.move(-1) },
            MenuRow(YouTubeStrings.moveDown, ICON_DOWN) { row.move(1) },
        )
    }
}
