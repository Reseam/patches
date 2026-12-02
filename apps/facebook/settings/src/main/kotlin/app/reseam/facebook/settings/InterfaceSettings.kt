// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object InterfaceSettings : SettingsGroup(FacebookStrings) {
    val disableHaptics by toggle(default = false, icon = Vector.lucide("vibrate-off"))
    val disableTransitions by toggle(default = false, icon = Vector.lucide("zap"))
    val systemEmoji by toggle(default = false, icon = Vector.lucide("face-slightly-smiling"))
}
