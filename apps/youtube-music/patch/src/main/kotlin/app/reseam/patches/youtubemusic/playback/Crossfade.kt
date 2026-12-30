// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.playerTimeMethod
import app.reseam.patches.youtubecommon.playingVideo
import app.reseam.patches.youtubecommon.videoStageEventConstructor
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.Crossfade
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val AUDIO_TRACK = "android.media.AudioTrack"

val crossfade = patch(YouTubeMusicPatchStrings.crossfade) {
    description(YouTubeMusicPatchStrings.crossfadeDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(playingVideo)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionAudio, YouTubeMusicSettings.crossfade))

    execute {
        videoStageEventConstructor.before { whenNotNull(param(1)) { Crossfade.setPlayback(param(4)) } }
        playerTimeMethod.before { Crossfade.setTime(param(0), param(2), param(3), param(8)) }

        val writes = bytecode.redirectCalls(AUDIO_TRACK, "write", Crossfade.write)
        check(writes > 0) { "The app writes no audio" }
        bytecode.redirectCalls(AUDIO_TRACK, "stop", Crossfade.stop)
        bytecode.redirectCalls(AUDIO_TRACK, "pause", Crossfade.pause)
        bytecode.redirectCalls(AUDIO_TRACK, "flush", Crossfade.flush)
        bytecode.redirectCalls(AUDIO_TRACK, "release", Crossfade.release)
    }
}
