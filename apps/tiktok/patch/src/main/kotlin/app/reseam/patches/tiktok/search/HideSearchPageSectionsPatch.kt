// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.search

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.lazyFlag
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
            lynxExperimentFlags.after { returnValue(SearchPage.withoutHiddenSections(result)) }
            gate(InterfaceSettings.hideVoiceSearch) { voiceSearchEnabled.alwaysReturn(false) }
            gate(InterfaceSettings.hideVisualSearch) { visualSearchEnabled.alwaysReturn(false) }
        }
    }

private val lynxExperimentFlags =
    method("lynxExperimentFlags") {
        inClass(klass("com.ss.android.ugc.aweme.spark.SparkHostApiImpl"))
        calls { owner("com.ss.android.ugc.aweme.settingsrequest.api.ISettingsRequestService") }
    }

private val voiceSearchEnabled =
    lazyFlag("voiceSearchEnabled", "voice_search_entrance_style", Type.Boolean)

private val visualSearchEnabled =
    lazyFlag("visualSearchEnabled", "enable_vision_search", Type.Boolean)
