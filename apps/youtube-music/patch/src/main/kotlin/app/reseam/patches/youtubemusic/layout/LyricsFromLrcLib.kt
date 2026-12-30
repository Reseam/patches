// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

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
import app.reseam.youtubemusic.lyrics.bindings.Lyrics
import app.reseam.youtubemusic.settings.LyricsSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val lyricsFromLrcLib = patch(YouTubeMusicPatchStrings.lyricsFromLrcLib) {
    description(YouTubeMusicPatchStrings.lyricsFromLrcLibDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(lyricsPanel)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionLyrics, LyricsSettings.lyricsFromLrcLib))

    execute {
        gate(LyricsSettings.lyricsFromLrcLib) {
            watchNextModelInit.before { rewriteWatchNext(Lyrics.withButton) }
        }
    }
}
