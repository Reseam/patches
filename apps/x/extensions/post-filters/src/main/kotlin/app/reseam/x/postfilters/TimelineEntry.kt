// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.bundle.descendants
import app.reseam.bundle.objects
import org.json.JSONArray
import org.json.JSONObject

private val MODULE_LISTS = listOf("items", "module_items")
private const val SORT_INDEX = "sort_index"
internal const val CONVERSATION = "VerticalConversation"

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
    val inModules = MODULE_LISTS.flatMap { key -> nodes.mapNotNull { node -> node.optJSONArray(key)?.let { node to it } } }
        .map { (node, items) -> items.removeEntries(if (node.optString("display_type") == CONVERSATION) withReplies(hidden) else hidden) }
    val inTimelines = nodes.mapNotNull { it.optJSONArray("entries") }
        .map { entries -> entries.removeEntries { hidden(it) || it.isEmptied } }
    return (inModules + inTimelines).any { it }
}

/** Also picks the replies under what [hidden] picks, which would stand there without the post they answer. */
private fun withReplies(hidden: (TimelineEntry) -> Boolean): (TimelineEntry) -> Boolean {
    val hiddenPosts = HashSet<String>()
    return { entry ->
        val post = entry.post?.shown
        (hidden(entry) || post?.repliesTo in hiddenPosts).also { if (it && post != null) hiddenPosts += post.id }
    }
}

/** The entries of every timeline in this response, modules as one. */
internal fun JSONObject.timelineEntries(): Sequence<JSONObject> =
    descendants().mapNotNull { it.optJSONArray("entries") }.flatMap { it.objects() }

/** Every post in the timelines of this response, a reposted one instead of its repost. */
internal fun JSONObject.timelinePosts(): Sequence<TimelinePost> =
    descendants().flatMap { node -> (MODULE_LISTS + "entries").asSequence().mapNotNull(node::optJSONArray) }
        .flatMap { it.objects() }
        .mapNotNull { TimelineEntry(it).post?.shown }

private fun JSONArray.removeEntries(hidden: (TimelineEntry) -> Boolean): Boolean {
    val dropped = (0 until length()).filter { index -> optJSONObject(index)?.let { hidden(TimelineEntry(it)) } == true }
    dropped.asReversed().forEach(::remove)
    return dropped.isNotEmpty()
}

/** Puts every post in each timeline of this response after the post it answers, and returns whether any moved. */
internal fun JSONObject.orderReplyChains(): Boolean {
    val nodes = descendants().toList()
    return (MODULE_LISTS + "entries").flatMap { key -> nodes.mapNotNull { it.optJSONArray(key) } }.map { it.orderReplyChain() }.any { it }
}

private fun JSONArray.orderReplyChain(): Boolean {
    val posts = (0 until length()).mapNotNull { index ->
        optJSONObject(index)?.let { entry -> TimelineEntry(entry).post?.let { IndexedValue(index, it to entry) } }
    }
    val ids = posts.mapTo(HashSet()) { it.value.first.id }
    val answers = posts.groupBy { post -> post.value.first.repliesTo?.takeIf(ids::contains) }
    val ordered = ArrayList<IndexedValue<Pair<TimelinePost, JSONObject>>>(posts.size)
    fun follow(parent: String?) {
        answers[parent].orEmpty().forEach { ordered += it; follow(it.value.first.id) }
    }
    follow(null)
    if (ordered.size != posts.size || ordered == posts) return false
    // Timelines show entries by their sort index, so each post takes the index of the place it moves to.
    val sortIndexes = posts.map { it.value.second.opt(SORT_INDEX) }
    posts.zip(ordered).forEachIndexed { i, (slot, post) ->
        put(slot.index, post.value.second.apply { sortIndexes[i]?.let { put(SORT_INDEX, it) } })
    }
    return true
}
