// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.navigation

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto

object BrowsePage {
    const val HOME = "FEwhat_to_watch"
    const val SUBSCRIPTIONS = "FEsubscriptions"
    const val LIBRARY = "FElibrary"
    const val CHANNEL_PREFIX = "UC"
    const val PLAYLIST_PREFIX = "VL"
    private val OWN_LISTS = setOf("FEhistory", LIBRARY, "FEdownloads", "FEmy_videos")

    /** The browse id of the page shown last, which stays when search or a video opens over it. */
    @Volatile
    var id: String? = null
        private set

    @Export
    @JvmStatic
    fun shown(endpoint: ByteArray) {
        id = Proto.bytes(endpoint, Endpoints.BROWSE)?.let { Proto.string(it, Endpoints.BROWSE_ID) }
    }

    @Export @JvmStatic fun beforeStop(): String? = id

    @Export
    @JvmStatic
    fun afterStop(onScreen: String?) {
        id = onScreen
    }

    val channelId: String?
        get() = id?.takeIf { it.startsWith(CHANNEL_PREFIX) }

    /** Whether [page] lists what the user watched, saved or uploaded. */
    fun isOwnList(page: String): Boolean = page in OWN_LISTS || page.startsWith(PLAYLIST_PREFIX)

    /** Whether YouTube chose what [page] lists, unlike a channel's page and the user's own lists. */
    fun isFeed(page: String): Boolean = !page.startsWith(CHANNEL_PREFIX) && !isOwnList(page)
}
