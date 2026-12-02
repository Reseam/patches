// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object SearchSettings : SettingsGroup(FacebookStrings) {
    val savedButton by toggle(default = false, icon = Vector.lucide("bookmark"))
    val dateRange by toggle(default = true, icon = Vector.lucide("calendar-range"))
    val postsAndVideosTabs by toggle(default = true, icon = Vector.lucide("list-filter"))
}
