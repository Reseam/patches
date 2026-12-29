// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.bookmarks

import app.reseam.x.api.GraphqlObserver
import app.reseam.x.api.GraphqlResponse

/** Changes the folders with the bookmarks: a removed one leaves its folders, and clearing all of them clears the folders too. */
internal object RemovedBookmarks : GraphqlObserver {
    override val isEnabled: Boolean
        get() = keepsFolders

    override fun observe(response: GraphqlResponse) {
        val remaining: (List<BookmarkFolder>) -> List<BookmarkFolder> = when (response.operation) {
            "BookmarkRemoveMutation" -> { folders -> folders.map { it - response.variables!!.getString("tweet_id") } }
            "BookmarkAllDeleteMutation" -> { _ -> emptyList() }
            else -> return
        }
        if (!response.json.has("errors")) FolderStore.edit(remaining)
    }
}
