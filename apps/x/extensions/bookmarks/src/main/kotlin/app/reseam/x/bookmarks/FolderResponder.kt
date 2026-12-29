// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.bookmarks

import app.reseam.bundle.jsonObject
import app.reseam.x.api.ApiRequest
import app.reseam.x.api.ApiResponder
import org.json.JSONObject

private const val DONE = "Done"

/** Answers what X's folder screens ask its server, which has folders for Premium accounts only. */
internal object FolderResponder : ApiResponder {
    private val answers: Map<String, (JSONObject) -> JSONObject> =
        mapOf(
            "GetBookmarkCollectionsQuery" to ::list,
            "BookmarkCollectionTimelineQuery" to ::timeline,
            "CreateBookmarkCollection" to ::create,
            "UpdateBookmarkCollectionMutation" to ::rename,
            "DeleteBookmarkCollectionMutation" to ::delete,
            "TweetAddToBookmarkCollectionMutation" to ::add,
            "BookmarkCollectionTweetDelete" to ::remove,
        )

    override val isEnabled: Boolean
        get() = keepsFolders

    override fun answers(request: ApiRequest) = request.operation in answers

    override fun respond(request: ApiRequest): String =
        jsonObject("data" to answers.getValue(request.operation)(request.variables ?: JSONObject())).toString()

    private fun list(asked: JSONObject): JSONObject {
        val folders = FolderStore.folders()
        val covers = FolderPosts.covers(folders.mapNotNull { it.newestPost }.toSet())
        return FolderShapes.folderList(folders.map { FolderShapes.listedFolder(it, covers[it.newestPost], asked.optString("tweet_id")) })
    }

    private fun timeline(asked: JSONObject): JSONObject {
        val folder = FolderStore.folder(asked.getString("collectionId"))
        return FolderShapes.folderTimeline(folder.id, FolderPosts.page(folder, asked.optString("cursor").toLongOrNull()))
    }

    private fun create(asked: JSONObject): JSONObject {
        val folder = BookmarkFolder(id = System.currentTimeMillis().toString(), name = asked.getString("name"))
        FolderStore.edit { it + folder }
        return jsonObject("bookmark_collection_create" to FolderShapes.folder(folder))
    }

    private fun rename(asked: JSONObject): JSONObject {
        FolderStore.edit(asked.folderId) { it.copy(name = asked.getString("name")) }
        return jsonObject("bookmark_collection_update" to FolderShapes.folder(FolderStore.folder(asked.folderId)))
    }

    private fun delete(asked: JSONObject): JSONObject {
        FolderStore.edit { folders -> folders.filter { it.id != asked.folderId } }
        return jsonObject("bookmark_collection_delete" to DONE)
    }

    private fun add(asked: JSONObject): JSONObject {
        FolderStore.edit(asked.folderId) { it + asked.getString("tweet_id") }
        return jsonObject("bookmark_collection_tweet_put" to DONE)
    }

    private fun remove(asked: JSONObject): JSONObject {
        FolderStore.edit(asked.folderId) { it - asked.getString("tweet_id") }
        return jsonObject("bookmark_collection_tweet_delete" to DONE)
    }

    private val JSONObject.folderId: String get() = getString("bookmark_collection_id")
}
