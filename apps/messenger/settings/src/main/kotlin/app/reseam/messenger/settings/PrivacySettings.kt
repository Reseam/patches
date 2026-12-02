// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object PrivacySettings : SettingsGroup(MessengerStrings) {
    val skipPasskey by toggle(default = false, icon = Vector.lucide("key-round"))
    val blockNearbyScans by toggle(default = true, icon = Vector.lucide("wifi-off"))
    val blockDeviceIdSharing by toggle(default = true, icon = Vector.lucide("fingerprint-pattern"))
    val notifyRestricted by toggle(default = false, icon = Vector.lucide("bell-ring"))
    val blockChatScreenshots by toggle(default = false, icon = Vector.lucide("shield"))
}
