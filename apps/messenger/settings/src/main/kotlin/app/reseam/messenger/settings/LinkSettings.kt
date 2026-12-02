// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object LinkSettings : SettingsGroup(MessengerStrings) {
    val openLinksExternally by toggle(default = false, icon = Vector.lucide("external-link"))
    val playVideoLinks by toggle(default = false, icon = Vector.lucide("circle-play"))
}
