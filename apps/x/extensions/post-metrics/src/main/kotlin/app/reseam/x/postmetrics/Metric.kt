// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postmetrics

import app.reseam.runtime.ToggleValue
import app.reseam.x.settings.TimelineSettings

internal enum class Metric(val hidden: ToggleValue?, val exact: ToggleValue, vararg val actions: String) {
    // Hidden views take their button with them.
    Views(null, TimelineSettings.exactViewCounts, "ViewCount"),
    Replies(TimelineSettings.hideReplyCounts, TimelineSettings.exactPostCounts, "Reply"),
    Reposts(TimelineSettings.hideRepostCounts, TimelineSettings.exactPostCounts, "Retweet", "UndoRetweet"),
    Likes(TimelineSettings.hideLikeCounts, TimelineSettings.exactPostCounts, "Favorite", "Unfavorite"),
    Bookmarks(TimelineSettings.hideBookmarkCounts, TimelineSettings.exactPostCounts, "AddToBookmarks", "RemoveFromBookmarks"),
}

private val metrics = Metric.entries.flatMap { metric -> metric.actions.map { it to metric } }.toMap()

internal fun metricOf(action: Enum<*>): Metric? = metrics[action.name]
