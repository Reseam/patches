// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object AdSettings : SettingsGroup(MessengerStrings) {
    val hideInboxPromotions by toggle(default = true, icon = Vector.lucide("megaphone-off"))
    val hideChatPromotions by toggle(default = true, icon = Vector.lucide("message-square-off"))
    val hideBusinessAdBanners by toggle(default = true, icon = Vector.lucide("badge-dollar-sign"))
    val hideEventPrompts by toggle(default = true, icon = Vector.lucide("calendar-x"))
    val hideReplySuggestions by toggle(default = false, icon = Vector.lucide("message-square-dashed"))
    val hideTypingSuggestions by toggle(default = false, icon = Vector.lucide("text-cursor-input"))
}
