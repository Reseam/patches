// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.nothingx.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action

object WatchSettings : SettingsGroup(NothingXStrings) {
    val showK1Tokens by action(icon = Vector.lucide("key-round"))
}
