// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.playingVideo
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.watchNextModelInit
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.queue.bindings.AiSongs
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val skipAiSongs = patch(YouTubeMusicPatchStrings.skipAiSongs) {
    description(YouTubeMusicPatchStrings.skipAiSongsDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(playingVideo)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionQueue, YouTubeMusicSettings.skipAiSongs))

    execute {
        appEntry { AiSongs.initialize() }
        gate(YouTubeMusicSettings.skipAiSongs) {
            watchNextModelInit.before { AiSongs.onQueue(protobufBytes(param(0))) }
        }
    }
}
