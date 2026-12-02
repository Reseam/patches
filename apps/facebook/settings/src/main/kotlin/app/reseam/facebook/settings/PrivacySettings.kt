// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object PrivacySettings : SettingsGroup(FacebookStrings) {
    val allowScreenshots by toggle(default = false, icon = Vector.lucide("camera"))
    val skipLocationPrompt by toggle(default = true, icon = Vector.lucide("map-pin-off"))
    val disableSearchHistory by toggle(default = false, icon = Vector.lucide("search-x"))
    val blockWatchHistory by toggle(default = false, icon = Vector.lucide("eye-off"))
    val blockWatchTime by toggle(default = false, icon = Vector.lucide("timer-off"))
}
