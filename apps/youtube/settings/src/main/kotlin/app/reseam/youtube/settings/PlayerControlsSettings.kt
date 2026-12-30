// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

private const val DOUBLE_TAP_SEEK_YOUTUBE = "youtube"

private val doubleTapSeekChoices =
    listOf(
        Choice(DOUBLE_TAP_SEEK_YOUTUBE, YouTubeStrings.doubleTapSeekYoutube),
        Choice("5", YouTubeStrings.doubleTapSeek5),
        Choice("10", YouTubeStrings.doubleTapSeek10),
        Choice("15", YouTubeStrings.doubleTapSeek15),
        Choice("20", YouTubeStrings.doubleTapSeek20),
        Choice("30", YouTubeStrings.doubleTapSeek30),
        Choice("60", YouTubeStrings.doubleTapSeek60),
    )

object PlayerControlsSettings : SettingsGroup(YouTubeStrings, YOUTUBE_KEYS) {
    val swipeBrightness by toggle(default = true)
    val swipeVolume by toggle(default = true)
    val swipeSwapSides by toggle(default = false)
    val swipeSpeed by toggle(default = false)
    val swipeSeek by toggle(default = false)
    val swipeNextPrevious by toggle(default = false)
    val swipeVolumeBoost by text(default = "0")
    val swipePressToEngage by toggle(default = false)
    val swipeHapticFeedback by toggle(default = true)
    val swipeRememberBrightness by toggle(default = true)
    val swipeRememberedBrightness by text(default = "")
    val swipeLowestValueEnableAutoBrightness by toggle(default = false)
    val swipeOverlayStyle by
        choice(
            default = "PROGRESS",
            choices =
                listOf(
                    Choice("CIRCULAR", YouTubeStrings.swipeOverlayStyleCircular),
                    Choice("PROGRESS", YouTubeStrings.swipeOverlayStyleProgress),
                    Choice("TEXT", YouTubeStrings.swipeOverlayStyleText),
                    Choice("NONE", YouTubeStrings.swipeOverlayStyleNone),
                ),
        )
    val swipeOverlayPosition by
        choice(
            default = "TOP",
            choices =
                listOf(
                    Choice("CENTER", YouTubeStrings.swipeOverlayPositionCenter),
                    Choice("TOP", YouTubeStrings.swipeOverlayPositionTop),
                ),
        )
    val swipeOverlayBackgroundOpacity by text(default = "70")
    val swipeOverlayProgressBrightnessColor by color(default = 0xFFFFFFFF, opacity = true)
    val swipeOverlayProgressVolumeColor by color(default = 0xFFFFFFFF, opacity = true)
    val swipeTextOverlaySize by text(default = "22")
    val swipeOverlayTimeout by text(default = "1000")
    val swipeThreshold by text(default = "30")
    val swipeVolumeSensitivity by text(default = "1")
    val swipeVolumeStep by text(default = "0")
    val swipeBrightnessStep by text(default = "1")
    val disableChapterSkipDoubleTap by toggle(default = false)
    val doubleTapSeekForward by choice(default = DOUBLE_TAP_SEEK_YOUTUBE, choices = doubleTapSeekChoices)
    val doubleTapSeekBack by choice(default = DOUBLE_TAP_SEEK_YOUTUBE, choices = doubleTapSeekChoices)
    val hapticsChapters by toggle(default = false)
    val hapticsPreciseSeeking by toggle(default = false)
    val hapticsPressAndHold by toggle(default = false)
    val hapticsSeekUndo by toggle(default = false)
    val hapticsZoom by toggle(default = false)
    val seekbarCustomColor by toggle(default = false)
    val seekbarCustomColorPrimary by color(default = 0xFFFF0033, opacity = true)
    val seekbarCustomColorAccent by color(default = 0xFFFF2791, opacity = true)
    val seekbarCustomColorLoaded by color(default = 0xB3FFFFFF, opacity = true)
    val seekbarCustomColorUnplayed by color(default = 0x33FFFFFF, opacity = true)
    val hideSeekbar by toggle(default = false)
    val hideSeekbarLabels by toggle(default = false)
    val hideProgressInHome by toggle(default = false)
    val hideProgressInSubscriptions by toggle(default = false)
    val hideProgressInSearch by toggle(default = false)
    val hideProgressInChannels by toggle(default = false)
    val hideSeekbarThumbnail by
        toggle(default = false, covers = listOf(hideProgressInHome, hideProgressInSubscriptions, hideProgressInSearch, hideProgressInChannels))
    val slideToSeek by toggle(default = false)
    val slideToSeekAtSpeed by toggle(default = false)
    val tapToSeek by toggle(default = false)
    val scrubbingPreview by toggle(default = false)
    val disablePreciseSeekingGesture by toggle(default = false)
    val playerButtonStyle by
        choice(
            default = "BOLD",
            choices =
                listOf(
                    Choice("BOLD", YouTubeStrings.playerButtonStyleBold),
                    Choice("THIN", YouTubeStrings.playerButtonStyleThin),
                ),
        )
    val copyVideoUrl by toggle(default = false)
    val copyVideoUrlTimestamp by toggle(default = true)
    val transcript by toggle(default = false)
    val lockScreenButton by toggle(default = false)
    val videoQualityDialogButton by toggle(default = false)
    val hideVideoQualityButtonBorder by toggle(default = false)
    val playbackSpeedDialogButton by toggle(default = false)
}
