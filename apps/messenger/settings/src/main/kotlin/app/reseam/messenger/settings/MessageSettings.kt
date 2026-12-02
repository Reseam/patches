// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object MessageSettings : SettingsGroup(MessengerStrings) {
    val keepDeletedMessages by toggle(default = false, icon = Vector.lucide("message-square-dot"))
    val hideMessagesByWords by toggle(default = false, icon = Vector.lucide("message-square-x"))
    val hiddenWords by text(default = "", multiline = true, takesEffect = TakesEffect.IMMEDIATELY)
    val messageLog by toggle(default = false, icon = Vector.lucide("scroll-text"))
    val viewMessageLog by action(icon = Vector.lucide("clock"))
    val clearMessageLog by action(icon = Vector.lucide("trash"))
}
