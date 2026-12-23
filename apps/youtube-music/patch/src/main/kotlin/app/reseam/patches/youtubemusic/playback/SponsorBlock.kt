// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.playingVideo
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.patches.youtubesavetodevice.afterDownloadStatus
import app.reseam.youtubecommon.settings.SponsorBlockSettings
import app.reseam.youtubecommon.settings.YouTubeCommonStrings
import app.reseam.youtubemusic.sponsorblock.bindings.DownloadedSegments
import app.reseam.youtubemusic.sponsorblock.bindings.SponsorBlock

val sponsorBlock = patch(YouTubeMusicPatchStrings.sponsorBlock) {
    description(YouTubeMusicPatchStrings.sponsorBlockDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(playingVideo)
    settings(
        youTubeMusicSettings,
        section(
            YouTubeMusicSettingsPages.Playback,
            YouTubeCommonStrings.sectionSponsorblock,
            SponsorBlockSettings.sbEnabled,
            SponsorBlockSettings.sbSponsor.automatic(),
            SponsorBlockSettings.sbSelfpromo.automatic(),
            SponsorBlockSettings.sbInteraction.automatic(),
            SponsorBlockSettings.sbIntro.automatic(),
            SponsorBlockSettings.sbOutro.automatic(),
            SponsorBlockSettings.sbPreview.automatic(),
            SponsorBlockSettings.sbHook.automatic(),
            SponsorBlockSettings.sbFiller.automatic(),
            SponsorBlockSettings.sbMusicOfftopic.automatic(),
            SponsorBlockSettings.sbToastOnSkip,
            SponsorBlockSettings.sbToastOnConnectionError,
            SponsorBlockSettings.sbTrackSkipCount,
            SponsorBlockSettings.sbMinSegmentDuration,
            SponsorBlockSettings.sbApiUrl,
        ),
    )

    execute {
        appEntry { SponsorBlock.initialize() }
        gate(SponsorBlockSettings.sbEnabled) {
            afterDownloadStatus { videoId, status -> DownloadedSegments.onDownloadStatus(videoId, status) }
        }
    }
}

// YouTube Music has no skip button or seekbar marks. It offers the behaviors that work without them,
// and shows a default that needs them as Ignore, which is what the extension does with it.
private fun ChoiceSetting.automatic() =
    copy(
        default = default.takeIf { it == "skip" || it == "skip-once" } ?: "ignore",
        choices = choices.filter { it.value == "skip" || it.value == "skip-once" || it.value == "ignore" },
    )
