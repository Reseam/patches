// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlaybackInFeeds")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.settings.FeedSettings

private const val PHONE = 1
private const val HOME = "FEwhat_to_watch"

// More of a page is asked for without its name.
@Volatile private var lastPageIsHome = false

/** The cards tablets get have no place for a player; the ones phones get do. */
@Export
fun homeFormFactor(original: Int, browseId: String?): Int {
    if (!browseId.isNullOrEmpty()) lastPageIsHome = browseId == HOME
    return if (FeedSettings.playbackInFeedsOnTablets.value && lastPageIsHome) PHONE else original
}
