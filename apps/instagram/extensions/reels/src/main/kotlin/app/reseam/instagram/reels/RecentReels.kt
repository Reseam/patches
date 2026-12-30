// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RecentReels")

package app.reseam.instagram.reels

import app.reseam.instagram.refs.reelMedia
import app.reseam.instagram.refs.takenAt
import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.runtime.Export
import java.util.concurrent.TimeUnit

internal const val FOR_YOU = "CLIPS_TAB"

@Export
fun recent(items: List<Any?>, source: Enum<*>?): List<Any?> {
    val days = PlaybackSettings.reelsAge.value.toLongOrNull()
    if (days == null || source?.name != FOR_YOU) return items
    val oldest = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis()) - TimeUnit.DAYS.toSeconds(days)
    val recent = items.filter { publishedAt(it) >= oldest }
    // Instagram loads the next page while the user swipes, so a page may not vanish as a whole.
    return recent.ifEmpty { listOfNotNull(items.maxByOrNull(::publishedAt)) }
}

/** Cards between Reels have no date and stay. */
private fun publishedAt(item: Any?): Long = reelMedia(item)?.let(::takenAt)?.toLong() ?: Long.MAX_VALUE
