// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object NotificationSettings : SettingsGroup(XStrings, X_KEYS) {
    val hideVerifiedNotificationsTab by toggle(default = false, icon = Vector.lucide("badge-check"))
    val hideMentionsNotificationsTab by toggle(default = false, icon = Vector.lucide("at-sign"))
    val hidePriorityNotificationsTab by toggle(default = false, icon = Vector.lucide("star"))
}
