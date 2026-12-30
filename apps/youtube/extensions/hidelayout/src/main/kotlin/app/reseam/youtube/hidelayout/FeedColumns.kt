// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedColumns")

package app.reseam.youtube.hidelayout

import app.reseam.runtime.ChoiceValue
import app.reseam.runtime.Export
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.settings.FeedSettings

/** A list that is not laid out yet has no [width]. */
@Export
fun feedColumns(original: Int, width: Int, height: Int): Int {
    if (width <= 0 || BrowsePage.id?.let(BrowsePage::isFeed) == false) return original
    return (if (width > height) FeedSettings.videosPerRowLandscape else FeedSettings.videosPerRowPortrait).columns ?: original
}

private val ChoiceValue.columns: Int?
    get() = value.toIntOrNull()
