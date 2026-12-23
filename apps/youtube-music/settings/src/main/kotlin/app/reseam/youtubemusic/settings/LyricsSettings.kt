// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object LyricsSettings : SettingsGroup(YouTubeMusicStrings) {
    val lyricsFromLrcLib by toggle(default = false)
    val lyricsTranslator by
        choice(
            default = "none",
            choices =
                listOf(
                    Choice("none", YouTubeMusicStrings.lyricsTranslatorNone),
                    Choice("reseam", Verbatim("Reseam Translate")),
                    Choice("google", Verbatim("Google Translate")),
                    Choice("ai", YouTubeMusicStrings.lyricsTranslatorAi),
                ),
        )
    val lyricsLanguage by text(default = "")
    val aiTranslatorModel by text(default = "openrouter/auto")
    val aiTranslatorKey by text(default = "", showValue = false)
    val aiTranslatorAddress by text(default = "https://openrouter.ai/api/v1")
    val romanizeLyrics by toggle(default = false)
}
