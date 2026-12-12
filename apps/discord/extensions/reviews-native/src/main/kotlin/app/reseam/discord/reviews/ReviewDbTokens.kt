// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.reviews

import android.content.Context

internal class ReviewDbTokens(context: Context) {
    private val preferences = context.getSharedPreferences("reseam.discord-reviewdb", Context.MODE_PRIVATE)

    operator fun get(account: String): String? = preferences.getString(account, null)

    operator fun set(account: String, token: String) = preferences.edit().putString(account, token).apply()

    fun remove(account: String) = preferences.edit().remove(account).apply()
}
