// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

private const val VIDEO_QUALITY_SAME_AS_WIFI = "wifi"

private val videoQualityChoices =
    listOf(
        Choice("-2", YouTubeStrings.videoQualityDefault2),
        Choice("144", YouTubeStrings.videoQualityDefault144),
        Choice("240", YouTubeStrings.videoQualityDefault240),
        Choice("360", YouTubeStrings.videoQualityDefault360),
        Choice("480", YouTubeStrings.videoQualityDefault480),
        Choice("720", YouTubeStrings.videoQualityDefault720),
        Choice("1080", YouTubeStrings.videoQualityDefault1080),
        Choice("1440", YouTubeStrings.videoQualityDefault1440),
        Choice("2160", YouTubeStrings.videoQualityDefault2160),
    )

object VideoSettings : SettingsGroup(YouTubeStrings, YOUTUBE_KEYS) {
    val sbVotingButton by toggle(default = false)
    val sbCreateNewSegment by toggle(default = false)
    val sbButtonIcon by
        choice(
            default = "SHIELD",
            choices =
                listOf(
                    Choice("SHIELD", YouTubeStrings.sbButtonIconShield),
                    Choice("LOGO", YouTubeStrings.sbButtonIconLogo),
                ),
        )
    val sbButtonPlace by
        choice(
            default = "BOTTOM",
            choices =
                listOf(
                    Choice("BOTTOM", YouTubeStrings.sbButtonPlaceBottom),
                    Choice("TOP", YouTubeStrings.sbButtonPlaceTop),
                ),
        )
    val sbPrivateUserId by text(default = "", takesEffect = TakesEffect.IMMEDIATELY)
    val sbSkipButtonPlace by
        choice(
            default = "RAISED",
            choices =
                listOf(
                    Choice("RAISED", YouTubeStrings.sbSkipButtonPlaceRaised),
                    Choice("CORNER", YouTubeStrings.sbSkipButtonPlaceCorner),
                ),
        )
    val sbCompactSkipButton by toggle(default = false)
    val sbSquareLayout by toggle(default = false)
    val sbAutoHideSkipButton by toggle(default = true)
    val sbAutoHideSkipButtonDuration by text(default = "4000")
    val sbUndoSkipButton by toggle(default = true)
    val sbVideoLengthWithoutSegments by toggle(default = false)
    val rydEnabled by toggle(default = true)
    val rydShorts by toggle(default = true)
    val rydDislikePercentage by toggle(default = false)
    val rydCompactLayout by toggle(default = false)
    val rydEstimatedLike by toggle(default = false)
    val rydFeedLikes by toggle(default = false)
    val rydToastOnConnectionError by toggle(default = true)
    val pauseOnAudioInterrupt by toggle(default = false)
    val keepPlayingOnAudioInterrupt by toggle(default = false)
    val disableStableVolume by toggle(default = false)
    val playLoudVideosAtFullVolume by toggle(default = false)
    val removeViewerDiscretionDialog by toggle(default = false)
    val seriesTracker by toggle(default = false)
    val unlockQueue by toggle(default = true)
    val restoreCastQueue by toggle(default = true)
    val videoQualityDefault by choice(default = "-2", choices = videoQualityChoices)
    val videoQualityDefaultMobile by
        choice(
            default = VIDEO_QUALITY_SAME_AS_WIFI,
            choices =
                listOf(
                    Choice(
                        VIDEO_QUALITY_SAME_AS_WIFI,
                        YouTubeStrings.videoQualityDefaultMobileSameAsWifi,
                    )
                ) + videoQualityChoices,
        )
    val shortsQualityDefault by choice(default = "-2", choices = videoQualityChoices)
    val shortsQualityDefaultMobile by
        choice(
            default = VIDEO_QUALITY_SAME_AS_WIFI,
            choices =
                listOf(
                    Choice(
                        VIDEO_QUALITY_SAME_AS_WIFI,
                        YouTubeStrings.videoQualityDefaultMobileSameAsWifi,
                    )
                ) + videoQualityChoices,
        )
    val rememberVideoQuality by toggle(default = false)
    val advancedVideoQualityMenu by toggle(default = true)
    val hidePremiumVideoQuality by toggle(default = false)
    val customPlaybackSpeedMenu by toggle(default = true)
    val restoreOldPlaybackSpeedMenu by toggle(default = false)
    val customPlaybackSpeeds by
        text(default = "0.25 0.5 0.75 1.0 1.25 1.5 1.75 2.0 2.5 3.0 4.0 5.0 6.0 7.0 8.0")
    val playbackSpeedTapAndHold by text(default = "2.0")
    val playbackSpeedDefault by text(default = "0")
    val musicVideosAtNormalSpeed by toggle(default = false)
    val rememberPlaybackSpeed by toggle(default = false)
    val removeBackgroundPlaybackRestrictions by toggle(default = true)
    val allowShortsBackgroundPlayback by toggle(default = false)
    val disableResumingPlaybackOnReturn by toggle(default = false)
}
