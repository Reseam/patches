// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.settings.LyricsSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val translateLyrics = patch(YouTubeMusicPatchStrings.translateLyrics) {
    description(YouTubeMusicPatchStrings.translateLyricsDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(lyricsPanel)
    settings(
        youTubeMusicSettings,
        with(LyricsSettings) {
            section(
                YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionLyrics,
                lyricsTranslator, lyricsLanguage, aiTranslatorModel, aiTranslatorKey, aiTranslatorAddress, romanizeLyrics,
            )
        },
    )
}
