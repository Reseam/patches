// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.toggle
import app.reseam.youtubecommon.settings.darkBackgrounds

object ThemeSettings : SettingsGroup(YouTubeMusicStrings) {
    val materialYou by toggle(default = false)
    val background by choice(default = "", choices = darkBackgrounds())
    val customBackground by color(default = 0xFF000000)
    val textColor by color(default = 0xFFFFFFFF)
    val playerButtonColor by color(default = 0xFFFFFFFF)
}
