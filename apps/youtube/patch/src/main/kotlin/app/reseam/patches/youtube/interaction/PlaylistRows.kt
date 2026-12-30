// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.browsePageHook
import app.reseam.patches.youtube.internal.cardMenusHook
import app.reseam.patches.youtube.internal.commandRouter
import app.reseam.patches.youtube.internal.registerMenuRows
import app.reseam.patches.youtube.internal.rowDraggingHook
import app.reseam.youtube.misc.bindings.PlaylistMenuRows
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.YouTubeStrings

val playlistRows = patch(YouTubePatchStrings.playlistRows) {
    description(YouTubePatchStrings.playlistRowsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(cardMenusHook, browsePageHook, commandRouter, rowDraggingHook)
    settings(
        youTubeSettings,
        section(YouTubeSettingsPages.Feed, YouTubeStrings.sectionPlaylists, FeedSettings.holdToReorder, FeedSettings.moveMenuItems, FeedSettings.goToChannelMenuItem),
    )

    execute {
        registerMenuRows(PlaylistMenuRows)
    }
}
