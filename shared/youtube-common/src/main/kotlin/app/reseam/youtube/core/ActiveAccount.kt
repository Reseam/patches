// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import android.content.Context

object ActiveAccount {
    private val preferences by lazy { YouTubeContext.applicationContext.getSharedPreferences("youtube", Context.MODE_PRIVATE) }

    val id: String?
        get() = preferences.getString("user_identity_id", null)

    val isIncognito: Boolean
        get() = preferences.getBoolean("IS_INCOGNITO_SESSION_IDENTITY", false)
}
