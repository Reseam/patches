// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubecommon.setPlaybackRate
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.menuItems
import app.reseam.patches.youtubemusic.core.songMenu
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.PlaybackSpeed
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val playbackSpeed = patch(YouTubeMusicPatchStrings.playbackSpeed) {
    description(YouTubeMusicPatchStrings.playbackSpeedDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(songMenu)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionSpeed, YouTubeMusicSettings.playbackSpeed))

    execute {
        PlaybackSpeed.setRate.implement {
            param(0).cast(setPlaybackRate.owner).call(setPlaybackRate, param(1), param(2).cast(setPlaybackRate.parameterTypes[1]))
            returnVoid()
        }
        setPlaybackRate.before { param(0).assign(PlaybackSpeed.rate(thisObject, param(0), param(1))) }
        menuItems.after { PlaybackSpeed.addRow(protobufBytes(param(0)), result) }
    }
}
