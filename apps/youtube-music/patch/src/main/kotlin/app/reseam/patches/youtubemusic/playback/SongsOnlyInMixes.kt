// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.rewriteWatchNext
import app.reseam.patches.youtubemusic.core.watchNextModelInit
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.queue.bindings.Mixes
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val songsOnlyInMixes = patch(YouTubeMusicPatchStrings.songsOnlyInMixes) {
    description(YouTubeMusicPatchStrings.songsOnlyInMixesDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionQueue, YouTubeMusicSettings.songsOnlyInMixes))

    execute {
        gate(YouTubeMusicSettings.songsOnlyInMixes) {
            watchNextModelInit.before { rewriteWatchNext(Mixes.songsInMix) }
        }
    }
}
