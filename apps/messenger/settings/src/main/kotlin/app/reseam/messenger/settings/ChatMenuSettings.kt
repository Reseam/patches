// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.toggle

object ChatMenuSettings : SettingsGroup(MessengerStrings) {
    val scheduledMessages by toggle(default = false, icon = Vector.lucide("calendar-clock"))
    val manageScheduledMessages by action(icon = Vector.lucide("calendar"))
    val trackContacts by toggle(default = false, icon = Vector.lucide("activity"))
    val showTrackedContacts by action(icon = Vector.lucide("clock"))
    val hideMarkAsRead by toggle(default = false, icon = Vector.lucide("mail-open"))
    val hideMarkAsUnread by toggle(default = false, icon = Vector.lucide("mail"))
    val hidePin by toggle(default = false, icon = Vector.lucide("pin"))
    val hideUnpin by toggle(default = false, icon = Vector.lucide("pin-off"))
    val hideArchive by toggle(default = false, icon = Vector.lucide("archive"))
    val hideDelete by toggle(default = false, icon = Vector.lucide("trash"))
    val hideLeave by toggle(default = false, icon = Vector.lucide("log-out"))
    val hideSelectChats by toggle(default = false, icon = Vector.lucide("list-checks"))
}
