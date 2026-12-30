// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.hide

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.MENU
import app.reseam.patches.youtube.internal.SPARSE_ARRAY
import app.reseam.patches.youtube.internal.browsePageHook
import app.reseam.patches.youtube.internal.cardMenusHook
import app.reseam.patches.youtube.internal.createPageMenu
import app.reseam.patches.youtube.internal.navigationBarHook
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtube.internal.registerMenuRows
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.hidelayout.bindings.BlockChannelRow
import app.reseam.youtube.hidelayout.bindings.BlockTube
import app.reseam.youtube.hidelayout.bindings.BlockedChannelsFilter
import app.reseam.youtube.hidelayout.bindings.BlockedChannelsPage
import app.reseam.youtube.hidelayout.bindings.ChannelPageMenu
import app.reseam.youtube.settings.FilterSettings
import app.reseam.youtube.settings.YouTubeStrings

val blockChannels = patch(YouTubePatchStrings.blockChannels) {
    description(YouTubePatchStrings.blockChannelsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(lithoFilter, cardMenusHook, browsePageHook, navigationBarHook, playerTypeHook, keywordFilter)
    settings(
        youTubeSettings,
        section(
            YouTubeSettingsPages.Filters,
            YouTubeStrings.sectionBlockedChannels,
            FilterSettings.blockedChannels,
            FilterSettings.blockChannelMenuItem,
            FilterSettings.importBlockTube,
        ),
        stored(FilterSettings.blockedChannelList),
    )

    execute {
        registerLithoFilter(BlockedChannelsFilter)
        registerMenuRows(BlockChannelRow)
        createPageMenu.after { ChannelPageMenu.addToPageMenu(paramOfType(MENU), paramOfType(SPARSE_ARRAY)) }
        onAction(FilterSettings.blockedChannels) { BlockedChannelsPage.showBlockedChannels(activity) }
        onAction(FilterSettings.importBlockTube) { BlockTube.importBlockTube(activity) }
    }
}
