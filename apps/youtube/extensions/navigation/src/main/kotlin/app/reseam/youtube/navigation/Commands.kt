// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.navigation

import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import java.lang.ref.WeakReference

/** Runs commands through the app's command router, as a tap inside YouTube does. */
object Commands {
    @Volatile private var router = WeakReference<Any>(null)

    @Export
    @JvmStatic
    fun setRouter(router: Any) {
        this.router = WeakReference(router)
    }

    /** Plays a video in the regular player. Call on the main thread. */
    fun openVideo(videoId: String): Boolean =
        route(
            Proto.Writer()
                .message(Endpoints.WATCH, Proto.Writer().string(Endpoints.WATCH_VIDEO_ID, videoId))
        )

    /** Opens a channel page. Call on the main thread. */
    fun openChannel(channelId: String): Boolean =
        route(
            Proto.Writer()
                .message(Endpoints.BROWSE, Proto.Writer().string(Endpoints.BROWSE_ID, channelId))
        )

    /** Runs a command. Call on the main thread. */
    fun route(endpoint: Proto.Writer): Boolean = route(endpoint.toByteArray())

    fun route(endpoint: ByteArray): Boolean {
        val current = router.get() ?: return false
        return try {
            dispatch(current, endpoint)
            true
        } catch (e: RuntimeException) {
            Logger.error(e) { "Could not route a command" }
            false
        }
    }

    // The router and the endpoint message are obfuscated, so the command router patch writes the body.
    @Export
    @JvmStatic
    external fun dispatch(router: Any, endpoint: ByteArray): Unit
}
