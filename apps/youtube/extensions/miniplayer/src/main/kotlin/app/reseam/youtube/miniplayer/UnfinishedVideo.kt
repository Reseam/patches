// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.miniplayer

import android.content.Context
import android.content.SharedPreferences
import app.reseam.youtube.core.YouTubeContext

// Where YouTube keeps the active account.
private const val YOUTUBE_PREFERENCES = "youtube"
private const val ACCOUNT_ID = "user_identity_id"
private const val IS_INCOGNITO = "IS_INCOGNITO_SESSION_IDENTITY"

internal data class UnfinishedVideo(
    val id: String,
    val title: String,
    val channel: String,
    val lengthSeconds: Long,
    val positionSeconds: Long,
)

/** The last video the active account left partway, kept on this device. */
internal object UnfinishedVideoStore {
    private const val ACCOUNT = "account"
    private const val ID = "id"
    private const val TITLE = "title"
    private const val CHANNEL = "channel"
    private const val LENGTH = "length"
    private const val POSITION = "position"

    private val preferences by lazy { preferences("reseam_unfinished_video") }
    private val youTube by lazy { preferences(YOUTUBE_PREFERENCES) }

    var video: UnfinishedVideo?
        get() {
            val id = preferences.getString(ID, null) ?: return null
            if (youTube.getBoolean(IS_INCOGNITO, false) || preferences.getString(ACCOUNT, null) != accountId) return null
            return UnfinishedVideo(
                id,
                preferences.getString(TITLE, null).orEmpty(),
                preferences.getString(CHANNEL, null).orEmpty(),
                preferences.getLong(LENGTH, 0),
                preferences.getLong(POSITION, 0),
            )
        }
        set(value) {
            if (youTube.getBoolean(IS_INCOGNITO, false)) return
            val edit = preferences.edit().clear()
            if (value != null) {
                edit.putString(ACCOUNT, accountId)
                    .putString(ID, value.id)
                    .putString(TITLE, value.title)
                    .putString(CHANNEL, value.channel)
                    .putLong(LENGTH, value.lengthSeconds)
                    .putLong(POSITION, value.positionSeconds)
            }
            edit.apply()
        }

    private val accountId: String?
        get() = youTube.getString(ACCOUNT_ID, null)

    private fun preferences(name: String): SharedPreferences =
        YouTubeContext.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
}
