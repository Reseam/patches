// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.bookmarks

import app.reseam.bundle.jsonObject
import app.reseam.x.api.timelineInstructions
import org.json.JSONObject

internal object FolderShapes {
    fun folder(folder: BookmarkFolder): JSONObject =
        jsonObject("__typename" to "BookmarkCollection", "id" to folder.id, "name" to folder.name)

    fun listedFolder(folder: BookmarkFolder, cover: JSONObject?, asked: String): JSONObject =
        folder(folder).put("media_results", cover).put("contains_requested_tweet", asked in folder)

    fun folderList(items: List<JSONObject>): JSONObject {
        val slice = jsonObject("items" to items, "slice_info" to jsonObject())
        return jsonObject("viewer" to jsonObject("user" to jsonObject("bookmark_collections_slice" to slice)))
    }

    fun folderTimeline(folderId: String, entries: List<JSONObject>): JSONObject {
        val timeline = jsonObject("id" to "Timeline:$folderId", "instructions" to timelineInstructions(entries))
        return jsonObject("timelineResponse" to jsonObject("id" to "TimelineResponse:$folderId", "timeline" to timeline))
    }
}
