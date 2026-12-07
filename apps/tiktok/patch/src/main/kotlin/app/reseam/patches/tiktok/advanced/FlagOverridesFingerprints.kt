// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.advanced

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.methods

// Getters read a flag by its String key; only the types the extension can override are hooked.
internal val settingsGetters =
    klass("com.bytedance.ies.abmock.SettingsManager").methods("settingsGetters") {
        hasParam(Type.String)
        custom { returnType in OVERRIDES }
    }

// The experiment manager special-cases this player key in its Boolean getter.
private val experimentManager =
    klass("experimentManager") { strings("player_setting_enable_ab_cache") }

internal val experimentGetters =
    experimentManager.methods("experimentGetters") {
        hasParam(Type.String)
        custom { returnType in OVERRIDES }
    }
