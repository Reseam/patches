// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object DisplaySettings : SettingsGroup(MessengerStrings) {
    val allowLandscape by toggle(default = false, icon = Vector.lucide("smartphone"))
    val refreshRate by choice(
        default = "default",
        choices = listOf(Choice("default", MessengerStrings.refreshRateDefault)) +
            listOf("60", "90", "120", "144").map { Choice(it, Verbatim("$it Hz")) },
        icon = Vector.lucide("gauge"),
    )
}
