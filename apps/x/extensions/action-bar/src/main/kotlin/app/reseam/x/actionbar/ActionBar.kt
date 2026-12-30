// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ActionBar")

package app.reseam.x.actionbar

import app.reseam.runtime.Export

private const val SHARE = "Share"
private const val VIEWS = "ViewCount"
private val dislikes = setOf("Dislike", "UndoDislike")

@Export external fun entryAction(entry: Any): Enum<*>

@Export external fun entryCount(entry: Any): Long?

@Export
fun removeShare(entries: MutableList<Any>) {
    entries.removeAll { entryAction(it).name == SHARE }
}

@Export
fun addBeforeShare(entries: MutableList<Any>, button: Any) {
    val share = entries.indexOfFirst { entryAction(it).name == SHARE }
    entries.add(if (share < 0) entries.size else share, button)
}

@Export
fun restoreViewsAfterDislike(entries: MutableList<Any>, originalEntries: List<Any>) {
    val dislike = entries.indexOfFirst { entryAction(it).name in dislikes }
    val views = originalEntries.firstOrNull { entryAction(it).name == VIEWS }
    if (dislike >= 0 && views != null) entries.add(dislike + 1, views)
}
