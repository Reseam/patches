// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LikesCount")

package app.reseam.x.history

import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.x.api.GraphqlObserver
import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.account
import app.reseam.x.api.fetch
import app.reseam.x.api.register
import app.reseam.x.settings.ProfileSettings
import java.text.NumberFormat
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.Executors

private val likes: MutableMap<Any?, Int> = Collections.synchronizedMap(WeakHashMap())

@Export fun init() = register(LikesCounter)

@Export
fun withCount(label: String): String =
    likes[account]?.takeIf { ProfileSettings.showLikesCount.value }?.let { "$label · ${NumberFormat.getIntegerInstance().format(it)}" } ?: label

/**
 * Asks for the count as X loads the account, so it is there when History opens, and again whenever a History tab
 * loads. Only X's older REST API still has it.
 */
private object LikesCounter : GraphqlObserver {
    private val TRIGGERS = setOf("ViewerUserQuery", "BookmarksTimelineQuery", "UserProfileFavoritesTimelineQuery")
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "Reseam-Likes").apply { isDaemon = true } }

    override val isEnabled: Boolean
        get() = ProfileSettings.showLikesCount.value

    override fun observe(response: GraphqlResponse) {
        if (response.operation !in TRIGGERS) return
        worker.execute {
            runCatching { fetch("/1.1/account/verify_credentials.json", "skip_status" to "true").getInt("favourites_count") }
                .onSuccess { likes[account] = it }
                .onFailure { Logger.warn(it) { "The likes count is unavailable" } }
        }
    }
}
