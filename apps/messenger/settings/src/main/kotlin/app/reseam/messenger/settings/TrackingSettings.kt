// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object TrackingSettings : SettingsGroup(MessengerStrings) {
    val blockAdTracking by toggle(default = true, icon = Vector.lucide("scan-eye"))
    val blockAnalyticsUploads by toggle(default = false, icon = Vector.lucide("cloud-off"))
    val blockAttentionTime by toggle(default = true, icon = Vector.lucide("timer-off"))
    val blockInboxAdLogs by toggle(default = true, icon = Vector.lucide("list-x"))
    val blockLiveConnectionLogs by toggle(default = true, icon = Vector.lucide("radio-tower"))
}
