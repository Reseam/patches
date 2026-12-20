// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.search

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.search.bindings.SearchPage
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideSearchPageSections =
    patch(TikTokPatchStrings.hideSearchPageSections) {
        description(TikTokPatchStrings.hideSearchPageSectionsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionSearch,
                InterfaceSettings.hideSearchSuggestions,
                InterfaceSettings.hideTrendingSearches,
                InterfaceSettings.hidePopularLive,
                InterfaceSettings.hideViralSongs,
                InterfaceSettings.hideMoviesAndShows,
                InterfaceSettings.hideCreationIdeas,
                InterfaceSettings.hideExplore,
                InterfaceSettings.hideVoiceSearch,
                InterfaceSettings.hideVisualSearch,
            ),
        )

        execute {
            gate(InterfaceSettings.hideSearchSuggestions) {
                suggestionsLoad.alwaysReturn()
                log.info(
                    "Search page sections: ${suggestionsLoad.descriptor} loads no suggestions, cached or new."
                )

                searchPagePreload.alwaysReturn(false)
                log.info(
                    "Search page sections: ${searchPagePreload.descriptor} disables the search page preload."
                )
            }

            lynxExperimentFlags.after {
                returnValue(call(SearchPage.withoutHiddenSections, result))
            }
            log.info(
                "Search page sections: ${lynxExperimentFlags.descriptor} turns off the flags of hidden sections."
            )

            gate(InterfaceSettings.hideVoiceSearch) { voiceSearchEnabled.alwaysReturn(false) }
            log.info("Search page sections: ${voiceSearchEnabled.descriptor} turns off voice search.")

            gate(InterfaceSettings.hideVisualSearch) { visionSearchEnabled.alwaysReturn(false) }
            log.info("Search page sections: ${visionSearchEnabled.descriptor} turns off visual search.")
        }
    }
