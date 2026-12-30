// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object HeaderSettings : SettingsGroup(MessengerStrings) {
    val headerWords by text(default = "")
    val headerFolder by folder(default = "", icon = Vector.lucide("folder-open"))
    val headerColor by choice(
        default = "own",
        choices = listOf(
            Choice("own", MessengerStrings.headerColorOwn),
            Choice("white", MessengerStrings.headerColorWhite),
            Choice("custom", MessengerStrings.headerColorCustom),
        ),
        icon = Vector.lucide("palette"),
    )
    val customHeaderColor by color(default = 0xFF0866FF, icon = Vector.lucide("pipette"))
    val centerHeader by toggle(default = false, icon = Vector.lucide("align-center-horizontal"))
}
