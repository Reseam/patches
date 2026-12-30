// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("OldestSortMenu")

package app.reseam.tiktok.profile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import app.reseam.runtime.Export
import app.reseam.tiktok.settings.TikTokStrings

/** TikTok's own sorts are Latest (0) and Popular (1). */
internal const val OLDEST_SORT = 2

private var oldestTapped = false

/**
 * Adds Oldest under Latest in a profile's sort [menu], from a second copy of its [layout]. A tap
 * runs Latest's own handler, and [sortValue] changes the sort it picks.
 */
@Export
fun addEntry(menu: ViewGroup, layout: Int, latestRow: Int, latestTick: Int) {
    val latest = menu.findViewById<View>(latestRow)
    val ticks = listOf(menu.findViewById(latestTick), lastLeaf(menu))
    val copy = LayoutInflater.from(menu.context).inflate(layout, null) as ViewGroup
    val oldest = copy.findViewById<ViewGroup>(latestRow)
    val oldestTick = copy.findViewById<View>(latestTick)

    (oldest.getChildAt(0) as TextView).text = TikTokStrings.sortOldest
    oldest.setOnClickListener {
        oldestTapped = true
        latest.performClick()
        oldestTapped = false
    }

    // Everything above Popular is Latest's row and the line under it.
    while (copy.childCount > 1) {
        val view = copy.getChildAt(0)
        copy.removeView(view)
        menu.addView(view, menu.childCount - 1)
    }
    menu.layoutParams?.height = ViewGroup.LayoutParams.WRAP_CONTENT

    menu.viewTreeObserver.addOnPreDrawListener {
        val other = ticks.any { it.visibility == View.VISIBLE }
        oldestTick.visibility = if (other) View.GONE else View.VISIBLE
        true
    }
}

@Export
fun sortValue(value: Int): Int {
    if (!oldestTapped) return value
    oldestTapped = false
    return OLDEST_SORT
}

private tailrec fun lastLeaf(view: View): View =
    if (view is ViewGroup) lastLeaf(view.getChildAt(view.childCount - 1)) else view
