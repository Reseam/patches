// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.toggle

object AppearanceSettings : SettingsGroup(XStrings, X_KEYS) {
    val darkTheme by
        choice(
            default = "lights_out",
            choices =
                listOf(
                    Choice("lights_out", XStrings.darkThemeLightsOut),
                    Choice("dim", XStrings.darkThemeDim),
                ),
            icon = Vector.lucide("moon"),
        )

    val accentColor by
        choice(
            default = "x",
            choices =
                listOf(
                    Choice("x", XStrings.accentColorX),
                    Choice("material_you", XStrings.accentColorMaterialYou),
                    Choice("custom", XStrings.accentColorCustom),
                ),
            icon = Vector.lucide("palette"),
        )
    val customAccentColor by color(default = 0xFF1D9BF0, icon = Vector.lucide("pipette"))
    val twitterBranding by toggle(default = false, icon = Vector.lucide("bird"))
}
