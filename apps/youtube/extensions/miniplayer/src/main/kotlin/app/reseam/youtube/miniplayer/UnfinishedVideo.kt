// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.miniplayer

import android.content.Context
import app.reseam.youtube.core.ActiveAccount
import app.reseam.youtube.core.YouTubeContext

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

    private val preferences by lazy { YouTubeContext.applicationContext.getSharedPreferences("reseam_unfinished_video", Context.MODE_PRIVATE) }

    var video: UnfinishedVideo?
        get() {
            val id = preferences.getString(ID, null) ?: return null
            if (ActiveAccount.isIncognito || preferences.getString(ACCOUNT, null) != ActiveAccount.id) return null
            return UnfinishedVideo(
                id,
                preferences.getString(TITLE, null).orEmpty(),
                preferences.getString(CHANNEL, null).orEmpty(),
                preferences.getLong(LENGTH, 0),
                preferences.getLong(POSITION, 0),
            )
        }
        set(value) {
            if (ActiveAccount.isIncognito) return
            val edit = preferences.edit().clear()
            if (value != null) {
                edit.putString(ACCOUNT, ActiveAccount.id)
                    .putString(ID, value.id)
                    .putString(TITLE, value.title)
                    .putString(CHANNEL, value.channel)
                    .putLong(LENGTH, value.lengthSeconds)
                    .putLong(POSITION, value.positionSeconds)
            }
            edit.apply()
        }
}
