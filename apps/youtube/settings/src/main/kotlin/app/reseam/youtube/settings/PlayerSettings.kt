// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object PlayerSettings : SettingsGroup(YouTubeStrings, YOUTUBE_KEYS) {
    val disableSignInToTvPopup by toggle(default = false)
    val disableAmbientMode by toggle(default = false)
    val ambientModeInLightTheme by toggle(default = false)
    val disableAutoplayInPlaylists by toggle(default = false)
    val disableAutoplayInPlaylistsButton by toggle(default = false)
    val disableInactivityPause by toggle(default = false)
    val playPlaylistsInReverse by toggle(default = false)
    val playPlaylistsInReverseButton by toggle(default = false)
    val skipMembersOnlyVideos by toggle(default = false)
    val disableFullscreenAmbientMode by toggle(default = true)
    val hideChannelBar by toggle(default = false)
    val hideChannelWatermark by toggle(default = true)
    val hideFullscreenQuickActions by toggle(default = false)
    val hideInfoPanels by toggle(default = true)
    val hideJoinMembershipButton by toggle(default = true)
    val hideMoreVideosButton by toggle(default = false)
    val hideNotifyMeButton by toggle(default = true)
    val hideRelatedVideos by toggle(default = false)
    val hideSubscribersCommunityGuidelines by toggle(default = true)
    val hideUploadTime by toggle(default = false)
    val hideVideoTitle by toggle(default = false)
    val openVideosFullscreen by toggle(default = false)
    val fullscreenVideoSize by
        choice(
            default = "FIT",
            choices =
                listOf(
                    Choice("FIT", YouTubeStrings.fullscreenVideoSizeFit),
                    Choice("FILL", YouTubeStrings.fullscreenVideoSizeFill),
                    Choice("STRETCH", YouTubeStrings.fullscreenVideoSizeStretch),
                    Choice("ZOOM", YouTubeStrings.fullscreenVideoSizeZoom),
                ),
        )
    val fullscreenVideoZoom by text(default = "125")
    val fullscreenVideoPosition by
        choice(
            default = "CENTER",
            choices =
                listOf(
                    Choice("CENTER", YouTubeStrings.fullscreenVideoPositionCenter),
                    Choice("TOP", YouTubeStrings.fullscreenVideoPositionTop),
                    Choice("BOTTOM", YouTubeStrings.fullscreenVideoPositionBottom),
                ),
        )
    val exitFullscreenAtEnd by toggle(default = false)
    val disablePinchToZoom by toggle(default = false)
    val shrinkFullscreenVideos by toggle(default = false)
    val hideMiniplayerOverlayButtons by toggle(default = false)
    val hideMiniplayerSubtext by toggle(default = false)
    val miniplayerStyle by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeStrings.miniplayerStyleDefault),
                    Choice("SEEK_BUTTONS_BELOW", YouTubeStrings.miniplayerStyleSeekButtonsBelow),
                    Choice("TITLE_BELOW", YouTubeStrings.miniplayerStyleTitleBelow),
                    Choice("PLAY_ON_VIDEO", YouTubeStrings.miniplayerStylePlayOnVideo),
                    Choice("EXPAND_ON_VIDEO", YouTubeStrings.miniplayerStyleExpandOnVideo),
                    Choice("BAR", YouTubeStrings.miniplayerStyleBar),
                ),
        )
    val miniplayerSeekButtons by toggle(default = false)
    val miniplayerWidthDip by text(default = "192")
    val compactMiniplayer by toggle(default = false)
    val disableMiniplayer by toggle(default = false)
    val continueWatching by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DEFAULT", YouTubeStrings.continueWatchingDefault),
                    Choice("ALWAYS", YouTubeStrings.continueWatchingAlways),
                    Choice("OFF", YouTubeStrings.continueWatchingOff),
                ),
        )
    val loopVideo by toggle(default = false)
    val loopVideoButton by toggle(default = false)
    val saveKidsVideos by toggle(default = false)
}
