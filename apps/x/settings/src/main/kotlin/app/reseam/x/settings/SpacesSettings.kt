// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object SpacesSettings : SettingsGroup(XStrings, X_KEYS) {
    val hideSpacesSharedPosts by toggle(default = false, icon = Vector.lucide("gallery-horizontal"))
    val hideSpacesReactions by toggle(default = false, icon = Vector.lucide("heart-plus"))
    val hideSpacesComments by toggle(default = false, icon = Vector.lucide("message-circle-off"))
}
