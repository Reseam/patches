// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.redditclient

import app.reseam.bundle.jsonObject
import app.reseam.redditclient.CommentNode.Companion.COMMENT_PREFIX
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

/**
 * The comments behind a "load more comments" stub, as /api/morechildren answered: each with its replies, in one
 * flat list. They are siblings, so one request for their parent's replies finds most of them. The rest, such as
 * top-level comments past the ones a post's page holds, are read one comment page each, [BATCH] at a time; a new
 * stub stands for those left over.
 */
internal class MoreChildren(private val api: RedditApi, params: Map<String, String>) {
    private val link = params.getValue("link_id").removePrefix("t3_")
    private val ids = params.getValue("children").split(',').filter(String::isNotEmpty)
    private val query = params.filterKeys { it !in OWN_PARAMS } + ("limit" to MAX_LIMIT)

    fun answer(): JSONObject =
        jsonObject("json" to jsonObject("errors" to JSONArray(), "data" to jsonObject("things" to JSONArray(things(ids)))))

    private fun things(ids: List<String>): List<JSONObject> {
        if (ids.isEmpty()) return emptyList()
        val chain = tree(ids.first(), MAX_CONTEXT) ?: return things(ids.drop(1))
        val first = chain.find(ids.first()) ?: return things(ids.drop(1))
        val depth = chain.depthOf(first.id) ?: 0
        val parent = first.parentId

        val loaded = linkedMapOf(first.id to first)
        if (ids.size > 1 && parent.startsWith(COMMENT_PREFIX)) {
            tree(parent.removePrefix(COMMENT_PREFIX))?.replies.orEmpty().filter { it.id in ids }.associateByTo(loaded) { it.id }
        }
        val missing = ids.filterNot(loaded::containsKey)
        pool.invokeAll(missing.take(BATCH).map { id -> Callable { tree(id)?.find(id) } })
            .mapNotNull { it.get() }
            .associateByTo(loaded) { it.id }

        val rest = missing.drop(BATCH)
        return ids.mapNotNull(loaded::get).flatMap { it.flatten(depth) } + listOfNotNull(stub(parent, rest, depth))
    }

    private fun tree(focus: String, context: String? = null): CommentNode? {
        val page = api.comments(link, focus, if (context == null) query else query + ("context" to context))
        return page.getJSONObject(1).listing().firstOrNull()
    }

    private fun stub(parent: String, ids: List<String>, depth: Int): JSONObject? {
        if (ids.isEmpty()) return null
        val data = jsonObject(
            "count" to ids.size,
            "name" to COMMENT_PREFIX + ids.first(),
            "id" to ids.first(),
            "parent_id" to parent,
            "depth" to depth,
            "children" to JSONArray(ids),
        )
        return jsonObject("kind" to "more", "data" to data)
    }

    private companion object {
        const val BATCH = 8
        const val MAX_LIMIT = "500"
        const val MAX_CONTEXT = "8"
        val OWN_PARAMS = setOf("link_id", "children", "api_type", "id", "limit_children", "depth", "r")
        val pool = Executors.newCachedThreadPool()
    }
}
