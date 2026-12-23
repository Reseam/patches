// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubecast.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.toggle

object CastSettings : SettingsGroup(CastStrings) {
    val castWithoutAds by toggle(default = true)
}
