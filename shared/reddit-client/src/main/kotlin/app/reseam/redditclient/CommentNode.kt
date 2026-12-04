// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.redditclient

import app.reseam.bundle.objects
import org.json.JSONObject

internal class CommentNode(private val thing: JSONObject) {
    private val data: JSONObject = thing.getJSONObject("data")

    val id: String = data.getString("id")
    val parentId: String = data.getString("parent_id")
    val replies: List<CommentNode> = (data.opt("replies") as? JSONObject)?.listing().orEmpty()

    fun find(id: String): CommentNode? = if (this.id == id) this else replies.firstNotNullOfOrNull { it.find(id) }

    fun depthOf(id: String): Int? = if (this.id == id) 0 else replies.firstNotNullOfOrNull { reply -> reply.depthOf(id)?.plus(1) }

    fun flatten(depth: Int): List<JSONObject> {
        data.put("depth", depth)
        if (thing.getString("kind") == COMMENT_KIND) data.put("replies", "")
        return listOf(thing) + replies.flatMap { it.flatten(depth + 1) }
    }

    companion object {
        const val COMMENT_KIND = "t1"
        const val COMMENT_PREFIX = "t1_"
    }
}

internal fun JSONObject.listing(): List<CommentNode> = getJSONObject("data").getJSONArray("children").objects().map(::CommentNode)
