// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object GhostSettings : SettingsGroup(MessengerStrings) {
    val hideReadReceipts by toggle(default = false, icon = Vector.lucide("check-check"))
    val markReadOnThisPhone by toggle(default = true, icon = Vector.lucide("mail-check"))
    val keepMarkAsReadLocal by toggle(default = false, icon = Vector.lucide("smartphone"))
    val hideDelivered by toggle(default = false, icon = Vector.lucide("check"))
    val hideTyping by toggle(default = false, icon = Vector.lucide("keyboard-off"))
    val hideStoryViews by toggle(default = false, icon = Vector.lucide("eye-off"))
    val appearOffline by toggle(default = false, icon = Vector.lucide("circle-dashed"))
    val hideScreenshotNotifications by toggle(default = false, icon = Vector.lucide("bell-off"))
}
