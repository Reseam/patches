// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object PrivacySettings : SettingsGroup(InstagramStrings) {
    val allowScreenshots by toggle(default = false, icon = Vector.lucide("camera"))
    val hideChats by toggle(default = true, icon = Vector.lucide("message-circle-off"))
    val hideAllChats by toggle(default = false, icon = Vector.lucide("message-square-off"))
}
