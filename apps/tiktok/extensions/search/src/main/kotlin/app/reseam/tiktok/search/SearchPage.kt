// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("SearchPage")

package app.reseam.tiktok.search

import app.reseam.runtime.Export
import app.reseam.runtime.Reseam
import app.reseam.tiktok.settings.InterfaceSettings

// The search page shows each of these sections only while its experiment flag is 1.
private val sectionFlags =
    mapOf(
        InterfaceSettings.hideTrendingSearches to "popular_search_version",
        InterfaceSettings.hidePopularLive to "has_transfer_tab_live",
        InterfaceSettings.hideViralSongs to "has_transfer_tab_music",
        InterfaceSettings.hideMoviesAndShows to "has_transfer_tab_film_tv",
        InterfaceSettings.hideCreationIdeas to "enable_csi_tab_crowd_fe",
        InterfaceSettings.hideExplore to "has_explore",
    )

/** The experiment flags a Lynx page reads, with the flags of hidden search page sections off. */
@Export
fun withoutHiddenSections(flags: Map<*, *>?): Map<*, *>? {
    if (flags == null || !Reseam.isStarted) return flags
    val hidden = sectionFlags.filter { (setting, flag) -> flag in flags && setting.value }.values
    if (hidden.isEmpty()) return flags
    return flags + hidden.associateWith { 0 }
}
