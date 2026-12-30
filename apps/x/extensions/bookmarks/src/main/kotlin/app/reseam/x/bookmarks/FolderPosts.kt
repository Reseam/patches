// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.bookmarks

import app.reseam.x.api.RemoteLookup
import app.reseam.x.api.RequestFailure
import app.reseam.x.api.bottomCursor
import app.reseam.x.api.fetchPosts
import app.reseam.x.api.postEntry
import app.reseam.x.api.unwrappedPost
import java.io.IOException
import org.json.JSONObject

private const val PAGE_SIZE = 20
private const val COVER_WAIT_MS = 1_000L

internal object FolderPosts {
    private val covers = RemoteLookup("Folder cover", fetch = ::fetchCovers)

    /** The first media of each of these posts. */
    fun covers(posts: Set<String>): Map<String, JSONObject> = covers.get(posts, COVER_WAIT_MS)

    /** The entries of a page of [folder], newest first. A page's cursor is when its last post was added. */
    fun page(folder: BookmarkFolder, cursor: Long?): List<JSONObject> {
        val left = folder.postsAddedAt.entries.filter { cursor == null || it.value < cursor }.sortedByDescending { it.value }
        val page = left.take(PAGE_SIZE)
        val posts = fetch(page.map { it.key })
        val entries = page.mapNotNull { (id, addedAt) -> posts[id]?.let { postEntry(id, it, sortIndex = addedAt) } }
        if (left.size == page.size) return entries
        val last = page.last().value
        return entries + bottomCursor(last.toString(), sortIndex = last - 1)
    }

    private fun fetch(ids: List<String>): Map<String, JSONObject> =
        try {
            if (ids.isEmpty()) emptyMap() else fetchPosts(ids)
        } catch (exception: IOException) {
            throw RequestFailure("The posts of a bookmark folder didn't load", exception)
        }

    private fun fetchCovers(ids: List<String>): Map<String, JSONObject> =
        fetchPosts(ids).mapNotNull { (id, results) -> firstMedia(results)?.let { id to it } }.toMap()

    private fun firstMedia(results: JSONObject): JSONObject? =
        results.getJSONObject("result").unwrappedPost.optJSONArray("media_entities")?.optJSONObject(0)?.optJSONObject("media_results")
}
