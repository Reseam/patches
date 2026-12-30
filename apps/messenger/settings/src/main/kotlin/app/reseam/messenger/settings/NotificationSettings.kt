// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object NotificationSettings : SettingsGroup(MessengerStrings) {
    val takeBreak by action(icon = Vector.lucide("coffee"))
    val quietEveryNight by toggle(default = false, icon = Vector.lucide("moon"))
    val quietFrom by text(default = "22:00")
    val quietUntil by text(default = "07:00")
    val markAllAsRead by toggle(default = false, icon = Vector.lucide("mail-open"))
    val clearAllNotifications by toggle(default = false, icon = Vector.lucide("trash"))
    val keepChatPopups by toggle(default = true, icon = Vector.lucide("message-square-more"))
    val quietCalls by toggle(default = false, icon = Vector.lucide("phone-off"))
    val openChatSound by toggle(default = false, icon = Vector.lucide("volume-2"))
    val soundsFolder by folder(default = "", icon = Vector.lucide("audio-waveform"), takesEffect = TakesEffect.IMMEDIATELY)
}
