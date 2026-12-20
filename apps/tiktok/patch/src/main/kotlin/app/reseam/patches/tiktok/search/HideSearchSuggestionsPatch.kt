// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.search

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideSearchSuggestions =
    patch(TikTokPatchStrings.hideSearchSuggestions) {
        description(TikTokPatchStrings.hideSearchSuggestionsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionSearch,
                InterfaceSettings.hideSearchSuggestions,
            ),
        )

        execute {
            gate(InterfaceSettings.hideSearchSuggestions) {
                suggestionsLoad.alwaysReturn()
                log.info(
                    "Hide search suggestions: ${suggestionsLoad.descriptor} loads no suggestions, cached or new."
                )

                searchPagePreload.alwaysReturn(false)
                log.info(
                    "Hide search suggestions: ${searchPagePreload.descriptor} disables the search page preload."
                )
            }
        }
    }
