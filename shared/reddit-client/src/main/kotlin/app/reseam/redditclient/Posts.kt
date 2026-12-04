// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.redditclient

import app.reseam.bundle.jsonObject
import app.reseam.bundle.objects
import org.json.JSONArray
import org.json.JSONObject

internal class Posts(private val api: RedditApi, private val names: List<String>, params: Map<String, String>) {
    private val query = params.filterKeys { it != "id" } + mapOf("limit" to "1", "depth" to "1")

    /** Null when some name is not a post's, since only posts have a comment page to read them from. */
    fun answer(): JSONObject? {
        if (names.isEmpty() || names.any { !it.startsWith(POST_PREFIX) }) return null
        val posts = names.flatMap { name ->
            api.comments(name.removePrefix(POST_PREFIX), null, query).getJSONObject(0).getJSONObject("data").getJSONArray("children").objects()
        }
        val data = jsonObject("children" to JSONArray(posts), "dist" to posts.size, "after" to JSONObject.NULL, "before" to JSONObject.NULL)
        return jsonObject("kind" to "Listing", "data" to data)
    }

    private companion object {
        const val POST_PREFIX = "t3_"
    }
}
