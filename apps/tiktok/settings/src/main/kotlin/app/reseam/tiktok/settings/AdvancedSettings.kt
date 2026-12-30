// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.text

object AdvancedSettings : SettingsGroup(TikTokStrings) {
    val flagOverrides by text(default = "", multiline = true, icon = Vector.lucide("square-terminal"))
}
