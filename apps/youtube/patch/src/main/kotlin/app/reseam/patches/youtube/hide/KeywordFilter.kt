// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.hide

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.navigationBarHook
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.hidelayout.bindings.KeywordContentFilter
import app.reseam.youtube.settings.FilterSettings
import app.reseam.youtube.settings.YouTubeStrings

internal val keywordFilter = patch {
    compatibleWith(YOUTUBE)
    dependsOn(lithoFilter, navigationBarHook, playerTypeHook)
    settings(
        youTubeSettings,
        section(
            YouTubeSettingsPages.Filters,
            YouTubeStrings.sectionKeywordFilter,
            FilterSettings.hideKeywordContentHome,
            FilterSettings.hideKeywordContentSubscriptions,
            FilterSettings.hideKeywordContentSearch,
            FilterSettings.hideKeywordContentComments,
            FilterSettings.hideKeywordContentPosts,
            FilterSettings.hideKeywordContentPhrases,
        ),
    )

    execute { registerLithoFilter(KeywordContentFilter) }
}
