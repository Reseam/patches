// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AutoReplySettings : SettingsGroup(MessengerStrings) {
    val autoReply by toggle(default = false, icon = Vector.lucide("reply"))
    val replyText by text(default = "", multiline = true)
    val replyToAny by toggle(default = false, icon = Vector.lucide("messages-square"))
    val triggerWords by text(default = "", multiline = true, takesEffect = TakesEffect.IMMEDIATELY)
}
