// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.*
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.*
import app.reseam.patches.youtube.internal.engagementPanelHook
import app.reseam.patches.youtube.internal.hookMainActivityKey
import app.reseam.patches.youtube.internal.hookMainActivityTouch
import app.reseam.patches.youtube.internal.lockModeHook
import app.reseam.patches.youtube.internal.mainActivityInputHook
import app.reseam.patches.youtube.internal.playerControls
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtube.internal.videoInformationHook
import app.reseam.patches.youtubecommon.audioTracks
import app.reseam.patches.youtubecommon.onAudioTrackStart
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.swipe.bindings.SwipeControls

val swipeControls = patch(YouTubePatchStrings.swipeControls) {
    description(YouTubePatchStrings.swipeControlsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(playerTypeHook, playerControls, engagementPanelHook, lockModeHook, videoInformationHook, mainActivityInputHook, audioTracks)
    settings(youTubeSettings, section(YouTubeSettingsPages.Controls, YouTubeStrings.sectionSwipeControls,
        PlayerControlsSettings.swipeBrightness, PlayerControlsSettings.swipeVolume,
        PlayerControlsSettings.swipeSwapSides,
        PlayerControlsSettings.swipeVolumeBoost, PlayerControlsSettings.swipeSpeed,
        PlayerControlsSettings.swipeSeek, PlayerControlsSettings.swipeNextPrevious,
        PlayerControlsSettings.swipePressToEngage, PlayerControlsSettings.swipeHapticFeedback,
        PlayerControlsSettings.swipeRememberBrightness, PlayerControlsSettings.swipeLowestValueEnableAutoBrightness,
        PlayerControlsSettings.swipeOverlayStyle, PlayerControlsSettings.swipeOverlayPosition,
        PlayerControlsSettings.swipeOverlayBackgroundOpacity,
        PlayerControlsSettings.swipeOverlayProgressBrightnessColor, PlayerControlsSettings.swipeOverlayProgressVolumeColor,
        PlayerControlsSettings.swipeTextOverlaySize, PlayerControlsSettings.swipeOverlayTimeout,
        PlayerControlsSettings.swipeThreshold, PlayerControlsSettings.swipeVolumeSensitivity,
        PlayerControlsSettings.swipeVolumeStep, PlayerControlsSettings.swipeBrightnessStep),
        stored(PlayerControlsSettings.swipeRememberedBrightness))

    execute {
        mainActivityOnCreate.after { SwipeControls.initialize(thisObject) }
        onAudioTrackStart(SwipeControls.follow)
        hookMainActivityTouch(SwipeControls.touch)
        hookMainActivityKey(SwipeControls.key)
    }
}
