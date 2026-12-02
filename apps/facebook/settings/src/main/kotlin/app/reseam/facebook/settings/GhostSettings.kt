// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object GhostSettings : SettingsGroup(FacebookStrings) {
    val hideTyping by toggle(default = false, icon = Vector.lucide("keyboard-off"))
    val hideReadReceipts by toggle(default = false, icon = Vector.lucide("message-circle"))
    val hideStorySeen by toggle(default = false, icon = Vector.lucide("eye-off"))
    val hideScreenshotNotifications by toggle(default = false, icon = Vector.lucide("bell-off"))
}
