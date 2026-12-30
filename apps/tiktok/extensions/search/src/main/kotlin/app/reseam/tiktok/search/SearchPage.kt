// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SearchPage")

package app.reseam.tiktok.search

import android.view.View
import app.reseam.runtime.Export
import app.reseam.tiktok.settings.InterfaceSettings

private val SECTION_FLAGS =
    mapOf(
        InterfaceSettings.hideTrendingSearches to "popular_search_version",
        InterfaceSettings.hidePopularLive to "has_transfer_tab_live",
        InterfaceSettings.hideViralSongs to "has_transfer_tab_music",
        InterfaceSettings.hideMoviesAndShows to "has_transfer_tab_film_tv",
        InterfaceSettings.hideCreationIdeas to "enable_csi_tab_crowd_fe",
        InterfaceSettings.hideExplore to "has_explore",
    )

@Export
fun withoutHiddenSections(flags: Map<*, *>): Map<*, *> {
    val hidden = SECTION_FLAGS.filter { (setting, flag) -> flag in flags && setting.value }.values
    return flags + hidden.associateWith { 0 }
}

/** TikTok makes the [row] visible again whenever the page opens. */
@Export
fun collapse(row: View) {
    row.layoutParams.height = 0
}
