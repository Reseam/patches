// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlaybackInFeeds")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.settings.FeedSettings

private const val PHONE = 1

/** The cards tablets get have no place for a player; the ones phones get do. */
@Export
fun homeFormFactor(original: Int, page: String?): Int =
    if (FeedSettings.playbackInFeedsOnTablets.value && page == BrowsePage.HOME) PHONE else original
