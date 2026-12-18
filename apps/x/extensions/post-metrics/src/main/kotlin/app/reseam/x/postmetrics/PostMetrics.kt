// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostMetrics")

package app.reseam.x.postmetrics

import app.reseam.runtime.Export
import app.reseam.x.settings.TimelineSettings
import java.text.NumberFormat
import java.util.WeakHashMap

// X's names for the action buttons.
private val hideToggles =
    mapOf(
        "Reply" to TimelineSettings.hideReplyCounts,
        "Retweet" to TimelineSettings.hideRepostCounts,
        "UndoRetweet" to TimelineSettings.hideRepostCounts,
        "Favorite" to TimelineSettings.hideLikeCounts,
        "Unfavorite" to TimelineSettings.hideLikeCounts,
        "AddToBookmarks" to TimelineSettings.hideBookmarkCounts,
        "RemoveFromBookmarks" to TimelineSettings.hideBookmarkCounts,
    )

private val openedActionBars = WeakHashMap<Any, Unit>()

/** Marks the action bar of a post shown on its own page. */
@Export
fun markOpened(actionBar: Any) {
    // Equal states share an entry, which must hold the state now drawn to outlive the earlier ones.
    openedActionBars.remove(actionBar)
    openedActionBars[actionBar] = Unit
}

/** The count an action button shows: null for a hidden one, which X draws like a count of zero. */
@Export
fun visibleCount(action: Any, count: String?, actionBar: Any?): String? {
    val hidden = hideToggles[(action as Enum<*>).name]?.value == true
    return count.takeUnless { hidden && !(TimelineSettings.showOpenedPostCounts.value && actionBar in openedActionBars) }
}

@Export fun hidesOpenedPostViews(): Boolean = TimelineSettings.hideViewCounts.value && !TimelineSettings.showOpenedPostCounts.value

@Export fun exactCount(count: Long): String = NumberFormat.getIntegerInstance().format(count)
