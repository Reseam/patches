// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object ThemeSettings : SettingsGroup(FacebookStrings) {
    val forceDarkMode by toggle(default = false, icon = Vector.lucide("moon"))
    val amoled by toggle(default = false, icon = Vector.lucide("contrast"))
    val accentColor by
        choice(
            default = "facebook",
            choices = listOf(
                Choice("facebook", FacebookStrings.accentColorFacebook),
                Choice("material_you", FacebookStrings.accentColorMaterialYou),
                Choice("custom", FacebookStrings.accentColorCustom),
            ),
            icon = Vector.lucide("palette"),
        )
    val customAccentColor by color(default = 0xFF0866FF, icon = Vector.lucide("pipette"))
    val badgeColor by
        choice(
            default = "facebook",
            choices = listOf(
                Choice("facebook", FacebookStrings.badgeColorFacebook),
                Choice("custom", FacebookStrings.badgeColorCustom),
            ),
            icon = Vector.lucide("badge"),
        )
    val customBadgeColor by color(default = 0xFFE41E3F, icon = Vector.lucide("pipette"))
    val logoColor by
        choice(
            default = "facebook",
            choices = listOf(
                Choice("facebook", FacebookStrings.logoColorFacebook),
                Choice("custom", FacebookStrings.logoColorCustom),
            ),
            icon = Vector.lucide("type"),
        )
    val customLogoColor by color(default = 0xFF0866FF, icon = Vector.lucide("pipette"))
    val headerText by text(default = "", icon = Vector.lucide("text-cursor-input"))
    val appIcon by
        choice(
            default = "default",
            choices = listOf(
                Choice("default", FacebookStrings.iconDefault),
                Choice("blue_fb", FacebookStrings.iconBlue),
                Choice("katana", FacebookStrings.iconClassic),
                Choice("quiet_cool", FacebookStrings.iconQuietCool),
                Choice("dreamy_ic", FacebookStrings.iconDreamy),
                Choice("loved_ic", FacebookStrings.iconLoved),
                Choice("fierce_ic", FacebookStrings.iconFierce),
                Choice("vaporwave_ic", FacebookStrings.iconVaporwave),
                Choice("fab_ic", FacebookStrings.iconFab),
                Choice("worldcup_ic", FacebookStrings.iconWorldCup),
            ),
            icon = Vector.lucide("image"),
        )
}
