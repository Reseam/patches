// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val pitchFollowsSpeed = patch(YouTubeMusicPatchStrings.pitchFollowsSpeed) {
    description(YouTubeMusicPatchStrings.pitchFollowsSpeedDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionSpeed, YouTubeMusicSettings.pitchFollowsSpeed))

    execute {
        gate(YouTubeMusicSettings.pitchFollowsSpeed) {
            playbackParameters.before { param(1).assign(param(0)) }
        }
    }
}

private val playbackParameters = klass("playback parameters") { strings("PlaybackParameters(speed=%.2f, pitch=%.2f)") }
    .method("<init>") { params(Type.Float, Type.Float) }
