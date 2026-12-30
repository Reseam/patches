// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ReadingPosition")

package app.reseam.x.timeline

import android.content.Context
import android.content.SharedPreferences
import app.reseam.bundle.jsonObject
import app.reseam.runtime.Export
import org.json.JSONArray
import org.json.JSONObject

private const val STORE = "reseam_x_reading_positions"
private const val KEPT_ENTRIES = 10
// What a page tells X to do before it shows the posts: empty the cache, scroll to the top.
private val startOver = setOf("TimelineClearCache", "TimelineNavigation")
private val homeTimelines = setOf("FOR_YOU", "FOLLOWING", "RANKED_FOLLOWING", "HOME_SUBSCRIBED")

private lateinit var store: SharedPreferences

@Export external fun entryId(entry: Any): String

@Export external fun scrollPosition(row: Int, offset: Int): Any

@Export external fun instructionType(instruction: Any): String

@Export external fun addedEntries(instruction: Any): MutableList<Any?>?

@Export external fun addedEntryId(entry: Any): String

/** The entries on the screen from the top one on, and how far that one is scrolled past. */
private class Position(val entries: List<String>, val offset: Int) {
    fun toJson(): String = jsonObject("entries" to JSONArray(entries), "offset" to offset).toString()

    companion object {
        fun fromJson(text: String): Position {
            val json = JSONObject(text)
            val entries = json.getJSONArray("entries")
            return Position(List(entries.length(), entries::getString), json.getInt("offset"))
        }
    }
}

@Export
fun init(context: Context) {
    store = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
}

@Export
fun isHome(timeline: Enum<*>): Boolean = timeline.name in homeTimelines

/**
 * Whether the posts Home loads by itself go above the cached ones. Pulling to refresh still replaces them. A post on
 * the screen stays where it is when the page has it again, or the list would follow it to the top.
 */
@Export
fun keepsCached(timeline: Enum<*>, refresh: Enum<*>, instructions: MutableList<Any>): Boolean {
    if (!isHome(timeline) || refresh.name != "AUTO_REFRESH") return false
    instructions.removeAll { instructionType(it) in startOver }
    // A page doesn't say whose it is, so a post on any account's screen stays.
    val shown = store.all.filterKeys { it.startsWith(key(timeline, "")) }.values.flatMap { Position.fromJson(it as String).entries }.toSet()
    instructions.mapNotNull(::addedEntries).forEach { added -> added.removeAll { it != null && addedEntryId(it) in shown } }
    return true
}

/** Keeps more than the top entry: an ad or a deleted post is gone after a restart. */
@Export
fun keep(accountId: Long, timeline: Enum<*>, entries: List<Any>, row: Int, offset: Int) {
    if (!isHome(timeline)) return
    val position = Position(entries.drop(row).take(KEPT_ENTRIES).map(::entryId), offset)
    store.edit().putString(key(timeline, accountId), position.toJson()).apply()
}

/** Where the first kept entry that is still in [entries] is now, or null when none is. */
@Export
fun find(accountId: Long, timeline: Enum<*>, entries: List<Any>): Any? {
    val position = store.getString(key(timeline, accountId), null)?.let(Position::fromJson) ?: return null
    val rows = entries.withIndex().associate { (row, entry) -> entryId(entry) to row }
    val found = position.entries.firstOrNull(rows::containsKey) ?: return null
    return scrollPosition(rows.getValue(found), if (found == position.entries.first()) position.offset else 0)
}

private fun key(timeline: Enum<*>, accountId: Any) = "${timeline.name} $accountId"
