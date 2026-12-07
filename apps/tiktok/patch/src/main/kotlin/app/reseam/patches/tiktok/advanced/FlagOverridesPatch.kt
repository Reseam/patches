// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.advanced

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.advanced.bindings.FlagOverrides
import app.reseam.tiktok.settings.AdvancedSettings
import app.reseam.tiktok.settings.TikTokStrings

internal val OVERRIDES =
    mapOf(
        Type.Boolean to FlagOverrides.booleanOverride,
        Type.Int to FlagOverrides.intOverride,
        Type.Long to FlagOverrides.longOverride,
        Type.String to FlagOverrides.stringOverride,
    )

val flagOverrides =
    patch(TikTokPatchStrings.flagOverrides) {
        description(TikTokPatchStrings.flagOverridesDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Advanced,
                TikTokStrings.sectionAdvanced,
                AdvancedSettings.flagOverrides,
            ),
        )

        execute {
            val getters = settingsGetters.all + experimentGetters.all
            check(getters.isNotEmpty()) { "No flag getters" }
            getters.forEach { getter ->
                val key = getter.parameterTypes.indexOf(Type.String)
                getter.after {
                    returnValue(call(OVERRIDES.getValue(getter.returnType), param(key), result))
                }
                log.info("Flag overrides: ${getter.descriptor} returns the override for its key.")
            }
        }
    }
