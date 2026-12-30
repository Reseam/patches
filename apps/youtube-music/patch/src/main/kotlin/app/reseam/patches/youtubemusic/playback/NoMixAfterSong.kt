// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.commandClass
import app.reseam.patches.youtubemusic.core.rewriteWatchNext
import app.reseam.patches.youtubemusic.core.startPlayback
import app.reseam.patches.youtubemusic.core.watchNextModelInit
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.queue.bindings.Mixes
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val noMixAfterSong = patch(YouTubeMusicPatchStrings.noMixAfterSong) {
    description(YouTubeMusicPatchStrings.noMixAfterSongDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionQueue, YouTubeMusicSettings.noMixAfterSong))

    execute {
        gate(YouTubeMusicSettings.noMixAfterSong) {
            startPlayback.before {
                val command = param(0).fieldOfType(commandClass.descriptor)
                whenNotNull(command) { Mixes.onStart(protobufBytes(command)) }
            }
            watchNextModelInit.before { rewriteWatchNext(Mixes.songOnly) }
        }
    }
}
