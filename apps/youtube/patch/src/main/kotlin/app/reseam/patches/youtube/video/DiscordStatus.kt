// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.video

import app.reseam.patch.appEntry
import app.reseam.patch.settings.section
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtube.internal.videoInformationHook
import app.reseam.patches.youtubecommon.discordStatusFor
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubespoof.afterVideoDetails
import app.reseam.youtube.playback.bindings.PublicVideos
import app.reseam.youtube.video.bindings.DiscordStatus
import app.reseam.youtube.video.bindings.FeedPreviews
import app.reseam.youtubecommon.settings.YouTubeCommonSettings
import app.reseam.youtubecommon.settings.YouTubeCommonStrings

val discordStatus = discordStatusFor(
    YOUTUBE,
    youTubeSettings,
    section(YouTubeSettingsPages.Player, YouTubeCommonStrings.sectionDiscord, YouTubeCommonSettings.discordStatus),
    playerTypeHook,
    videoInformationHook,
) {
    appEntry {
        FeedPreviews.ignore()
        DiscordStatus.showPlayback()
    }
    afterVideoDetails { whenEnabled(YouTubeCommonSettings.discordStatus) { PublicVideos.onVideoDetails(protobufBytes(it)) } }
}
