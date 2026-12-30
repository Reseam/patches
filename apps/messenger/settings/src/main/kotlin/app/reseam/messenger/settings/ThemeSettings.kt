// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.toggle

object ThemeSettings : SettingsGroup(MessengerStrings) {
    val accentColor by choice(
        default = "messenger",
        choices = listOf(
            Choice("messenger", MessengerStrings.accentColorMessenger),
            Choice("material_you", MessengerStrings.accentColorMaterialYou),
            Choice("custom", MessengerStrings.accentColorCustom),
        ),
        icon = Vector.lucide("palette"),
    )
    val customAccentColor by color(default = 0xFF0866FF, icon = Vector.lucide("pipette"))
    val lightModeAccent by toggle(default = false, icon = Vector.lucide("sun"))
    val paletteStyle by choice(
        default = "tonal_spot",
        choices = listOf(
            Choice("tonal_spot", MessengerStrings.paletteTonalSpot),
            Choice("neutral", MessengerStrings.paletteNeutral),
            Choice("vibrant", MessengerStrings.paletteVibrant),
            Choice("expressive", MessengerStrings.paletteExpressive),
            Choice("rainbow", MessengerStrings.paletteRainbow),
            Choice("fruit_salad", MessengerStrings.paletteFruitSalad),
            Choice("monochrome", MessengerStrings.paletteMonochrome),
        ),
        icon = Vector.lucide("swatch-book"),
    )
    val darkBackground by choice(
        default = "messenger",
        choices = listOf(
            Choice("messenger", MessengerStrings.darkBackgroundMessenger),
            Choice("black", MessengerStrings.darkBackgroundBlack),
            Choice("material_you", MessengerStrings.darkBackgroundMaterialYou),
            Choice("custom", MessengerStrings.darkBackgroundCustom),
        ),
        icon = Vector.lucide("moon-star"),
    )
    val customDarkBackground by color(default = 0xFF101418, icon = Vector.lucide("pipette"))
    val lightModeGrays by toggle(default = false, icon = Vector.lucide("sun-dim"))
    val squareAvatars by toggle(default = false, icon = Vector.lucide("square-user"))
    val roundAvatarCorners by toggle(default = true, icon = Vector.lucide("square-dashed"))
    val storyRingWidth by choice(
        default = "default",
        choices = listOf(Choice("default", MessengerStrings.storyRingDefault)) +
            listOf("2", "1.5", "1").map { Choice(it, Verbatim("$it dp")) } +
            Choice("0", MessengerStrings.storyRingHidden),
        icon = Vector.lucide("circle-dashed"),
    )
    val blurBehindMenus by toggle(default = false, icon = Vector.lucide("droplet"))
    val slideChats by toggle(default = false, icon = Vector.lucide("move-horizontal"))
    val systemEmoji by toggle(default = false, icon = Vector.lucide("face-grinning"))
}
