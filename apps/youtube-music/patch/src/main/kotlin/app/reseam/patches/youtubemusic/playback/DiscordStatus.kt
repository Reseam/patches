// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.appEntry
import app.reseam.patch.settings.section
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.youtubecommon.discordStatusFor
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.patches.youtubespoof.afterVideoDetails
import app.reseam.youtube.playback.bindings.PublicVideos
import app.reseam.youtubecommon.settings.YouTubeCommonSettings
import app.reseam.youtubecommon.settings.YouTubeCommonStrings
import app.reseam.youtubemusic.playback.bindings.DiscordStatus

val discordStatus = discordStatusFor(
    YOUTUBE_MUSIC,
    youTubeMusicSettings,
    section(YouTubeMusicSettingsPages.Playback, YouTubeCommonStrings.sectionDiscord, YouTubeCommonSettings.discordStatus),
) {
    appEntry { DiscordStatus.showPlayback() }
    afterVideoDetails { whenEnabled(YouTubeCommonSettings.discordStatus) { PublicVideos.onVideoDetails(protobufBytes(it)) } }
}
