// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.bookmarks

import app.reseam.bundle.jsonObject
import org.json.JSONObject

internal data class BookmarkFolder(val id: String, val name: String, val postsAddedAt: Map<String, Long> = emptyMap()) {
    val newestPost: String? get() = postsAddedAt.maxByOrNull { it.value }?.key

    operator fun contains(post: String) = post in postsAddedAt

    // Pages are cut by this time, so no two posts share one.
    operator fun plus(post: String): BookmarkFolder {
        if (post in this) return this
        val newest = postsAddedAt.values.maxOrNull() ?: 0
        return copy(postsAddedAt = postsAddedAt + (post to maxOf(System.currentTimeMillis(), newest + 1)))
    }

    operator fun minus(post: String) = copy(postsAddedAt = postsAddedAt - post)

    fun toJson(): JSONObject = jsonObject("id" to id, "name" to name, "posts" to JSONObject(postsAddedAt))

    companion object {
        fun of(json: JSONObject): BookmarkFolder {
            val posts = json.getJSONObject("posts")
            return BookmarkFolder(json.getString("id"), json.getString("name"), posts.keys().asSequence().associateWith(posts::getLong))
        }
    }
}
