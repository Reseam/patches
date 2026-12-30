// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.playingVideo
import app.reseam.patches.youtubecommon.videoStageEventConstructor
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.musicActivityOnCreate
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtube.core.bindings.YouTubeContext
import app.reseam.youtubemusic.layout.bindings.Fullscreen
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val exitFullscreenAtEnd = patch(YouTubeMusicPatchStrings.exitFullscreenAtEnd) {
    description(YouTubeMusicPatchStrings.exitFullscreenAtEndDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(playingVideo)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionPlayer, YouTubeMusicSettings.exitFullscreenAtEnd))

    execute {
        appEntry { Fullscreen.initialize() }
        gate(YouTubeMusicSettings.exitFullscreenAtEnd) {
            musicActivityOnCreate.before { YouTubeContext.setMainActivity(thisObject) }
            videoStageEventConstructor.before { Fullscreen.onStage(param(0)) }
        }
    }
}
