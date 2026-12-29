// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GhostSettings : SettingsGroup(InstagramStrings) {
    val hideTyping by toggle(default = false, icon = Vector.lucide("keyboard-off"))
    val hideDmSeen by toggle(default = false, icon = Vector.lucide("message-circle"))
    val hideStorySeen by toggle(default = false, icon = Vector.lucide("eye-off"))
    val hideLiveSeen by toggle(default = false, icon = Vector.lucide("radio"))
    val hideScreenshotNotifications by toggle(default = false, icon = Vector.lucide("bell-off"))
    val quickSwitch by toggle(default = false, icon = Vector.lucide("ghost"))
    val pausedOptions by text(default = "")
}
