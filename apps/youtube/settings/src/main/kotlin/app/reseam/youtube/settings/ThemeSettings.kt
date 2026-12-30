// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.toggle
import app.reseam.youtubecommon.settings.backgrounds
import app.reseam.youtubecommon.settings.darkBackgrounds

object ThemeSettings : SettingsGroup(YouTubeStrings, YOUTUBE_KEYS) {
    val materialYou by toggle(default = false)
    val darkBackground by choice(default = "", choices = darkBackgrounds(Choice("FF0F0F0F", YouTubeStrings.darkBackgroundYoutube)))
    val customDarkBackground by color(default = 0xFF000000)
    val darkTextColor by color(default = 0xFFF1F1F1)
    val lightBackground by
        choice(
            default = "",
            choices =
                backgrounds(
                    Choice("FFFFFFFF", YouTubeStrings.lightBackgroundWhite),
                    Choice("FFF2F2F4", YouTubeStrings.lightBackgroundSilver),
                    Choice("FFFAF4E6", YouTubeStrings.lightBackgroundIvory),
                    Choice("FFEAF2FB", YouTubeStrings.lightBackgroundSky),
                    Choice("FFEAF5EE", YouTubeStrings.lightBackgroundMint),
                    Choice("FFF1ECFA", YouTubeStrings.lightBackgroundLavender),
                    Choice("FFFBECEF", YouTubeStrings.lightBackgroundRose),
                ),
        )
    val customLightBackground by color(default = 0xFFFFFFFF)
    val lightTextColor by color(default = 0xFF0F0F0F)
    val playerButtonColor by color(default = 0xFFFFFFFF)
}
