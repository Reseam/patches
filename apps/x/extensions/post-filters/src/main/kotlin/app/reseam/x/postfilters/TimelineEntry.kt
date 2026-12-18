// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.bundle.descendants
import app.reseam.bundle.objects
import org.json.JSONArray
import org.json.JSONObject

private val MODULE_LISTS = listOf("items", "module_items")

/** One thing in a timeline response: a post, an account, a page cursor, or a module of these. */
internal class TimelineEntry(private val json: JSONObject) {
    private val id: String get() = json.optString("entry_id")

    private val content: JSONObject?
        get() = json.optJSONObject("content")?.optJSONObject("content") ?: json.optJSONObject("item")?.optJSONObject("content")

    private val items: JSONArray? get() = json.optJSONObject("content")?.optJSONArray("items")

    val post: TimelinePost?
        get() = content?.optJSONObject("tweet_results")?.optJSONObject("result")?.let(::TimelinePost)

    // Search suggestions hold the account in the item itself.
    val account: TimelineAccount?
        get() = (content ?: json).optJSONObject("user_results")?.optJSONObject("result")?.let(::TimelineAccount)

    val isCursor: Boolean get() = "cursor-" in id

    val isNextPage: Boolean get() = id.startsWith("cursor-bottom-")

    /** Replies come as modules of a post and what its readers answered. */
    val isReplyThread: Boolean get() = items != null && id.startsWith("conversationthread-")

    val isAuthorsThread: Boolean
        get() = items?.objects().orEmpty().any { TimelineEntry(it).content?.optString("tweet_display_type") == "SelfThread" }

    val isEmptied: Boolean get() = items?.objects()?.all { TimelineEntry(it).isCursor } == true
}

/** Drops the entries that [hidden] picks from every timeline in this response, and returns whether it dropped any. */
internal fun JSONObject.removeTimelineEntries(hidden: (TimelineEntry) -> Boolean): Boolean {
    val nodes = descendants().toList()
    val inModules = MODULE_LISTS.flatMap { key -> nodes.mapNotNull { it.optJSONArray(key) } }.map { it.removeEntries(hidden) }
    val inTimelines = nodes.mapNotNull { it.optJSONArray("entries") }
        .map { entries -> entries.removeEntries { hidden(it) || it.isEmptied } }
    return (inModules + inTimelines).any { it }
}

private fun JSONArray.removeEntries(hidden: (TimelineEntry) -> Boolean): Boolean {
    val dropped = (length() - 1 downTo 0).filter { index -> optJSONObject(index)?.let { hidden(TimelineEntry(it)) } == true }
    dropped.forEach(::remove)
    return dropped.isNotEmpty()
}
