// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SearchTabs")

package app.reseam.facebook.search

import android.content.Context
import app.reseam.facebook.settings.SearchSettings
import app.reseam.runtime.Export

private val added = listOf("BLENDED_STORIES", "BLENDED_SHOWS_HOME")
private const val REELS = "REELS"

@Volatile private var tapped: String? = null

// Facebook's own label table: the tap handler opens any tab it lists.
@Export external fun labels(context: Context): Map<String, Enum<*>>

@Export external fun chip(selected: Boolean, label: String): Any

@Export external fun label(chip: Any): String

@Export
fun tapped(label: String?) {
    tapped = label
}

// A tap redraws the row from the chips Facebook stored, so ours come back on every draw with the tapped one selected.
@Export
fun chips(context: Context, chips: List<Any?>): List<Any?> {
    if (!SearchSettings.postsAndVideosTabs.value) return chips
    val tabs = labels(context)
    val shown = chips.filterNotNull().map(::label).toSet()
    val missing = added.mapNotNull { tab -> tabs.entries.firstOrNull { it.value.name == tab }?.key }.filter { it !in shown }
    if (missing.isEmpty()) return chips
    val reels = chips.indexOfFirst { it != null && tabs[label(it)]?.name == REELS }
    val at = if (reels >= 0) reels + 1 else chips.size
    return chips.toMutableList().apply { addAll(at, missing.map { chip(it == tapped, it) }) }
}
