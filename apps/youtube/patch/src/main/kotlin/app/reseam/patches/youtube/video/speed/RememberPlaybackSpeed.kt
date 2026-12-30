// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.video.speed

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.onCreateHook
import app.reseam.patches.youtube.internal.userSelectedPlaybackSpeedHook
import app.reseam.patches.youtube.internal.videoInformationHook
import app.reseam.patches.youtube.internal.watchNextConstructor
import app.reseam.patches.youtube.internal.watchNextPlayerOverlay
import app.reseam.patches.youtube.internal.watchNextVideoId
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.speed.bindings.MusicVideos
import app.reseam.youtube.speed.bindings.RememberPlaybackSpeed

val rememberPlaybackSpeed = patch(YouTubePatchStrings.rememberPlaybackSpeed) {
    description(YouTubePatchStrings.rememberPlaybackSpeedDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, videoInformationHook, customPlaybackSpeed)
    settings(youTubeSettings, section(YouTubeSettingsPages.Video, YouTubeStrings.sectionPlaybackSpeed, VideoSettings.playbackSpeedDefault, VideoSettings.musicVideosAtNormalSpeed, VideoSettings.rememberPlaybackSpeed))

    execute {
        onCreateHook(RememberPlaybackSpeed.newVideoStarted)
        userSelectedPlaybackSpeedHook(RememberPlaybackSpeed.userSelectedPlaybackSpeed)
        oldPlaybackSpeedMenu.before { RememberPlaybackSpeed.applyDefaultPlaybackSpeed() }
        gate(VideoSettings.musicVideosAtNormalSpeed) {
            watchNextConstructor.after {
                val overlay = thisObject.field(watchNextPlayerOverlay)
                whenNotNull(overlay) { MusicVideos.videoOpened(thisObject.field(watchNextVideoId), protobufBytes(overlay)) }
            }
        }
    }
}
