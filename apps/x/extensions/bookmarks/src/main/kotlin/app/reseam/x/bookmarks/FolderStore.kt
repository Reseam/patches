// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.bookmarks

import android.content.Context
import android.content.SharedPreferences
import app.reseam.bundle.objects
import app.reseam.x.api.CURRENT_USER
import app.reseam.x.api.appPreferences
import app.reseam.x.settings.ProfileSettings
import org.json.JSONArray
import org.json.JSONObject

/** The current account's folders, kept in a setting for the settings backup to carry them. */
internal object FolderStore {
    private lateinit var preferences: SharedPreferences

    fun init(context: Context) {
        preferences = context.appPreferences()
    }

    fun folders(): List<BookmarkFolder> = accounts().optJSONArray(accountId)?.objects().orEmpty().map(BookmarkFolder::of)

    fun folder(id: String): BookmarkFolder = folders().first { it.id == id }

    @Synchronized
    fun edit(change: (List<BookmarkFolder>) -> List<BookmarkFolder>) {
        val folders = change(folders()).map(BookmarkFolder::toJson)
        ProfileSettings.savedBookmarkFolders.value = accounts().put(accountId, JSONArray(folders)).toString()
    }

    fun edit(id: String, change: (BookmarkFolder) -> BookmarkFolder) =
        edit { folders -> folders.map { if (it.id == id) change(it) else it } }

    private val accountId: String get() = preferences.getLong(CURRENT_USER, 0).toString()

    private fun accounts() = JSONObject(ProfileSettings.savedBookmarkFolders.value.ifEmpty { "{}" })
}
