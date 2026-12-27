// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.ailabels

import android.util.LruCache
import app.reseam.youtube.core.LikeCommand
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.number
import java.util.concurrent.CompletableFuture

/**
 * The videos of watch pages. A title does not name its video, but the buttons below it do, and the tracking of both has
 * the time of the response they came in.
 */
internal object WatchPages {
    private const val REMEMBERED = 50
    private const val COMMAND_TRACKING = 2
    private const val EVENT = 4
    private const val TIME = 1

    private val videoIds = LruCache<Long, CompletableFuture<String>>(REMEMBERED)

    fun rememberVideo(actionBar: ByteArray) {
        val command = LikeCommand.find(actionBar) ?: return
        val tracking = Proto.bytes(command, COMMAND_TRACKING) ?: return
        LikeCommand.videoId(command)?.let { videoId(tracking)?.complete(it) }
    }

    /** The video of the page that something with this [tracking] is on, once its buttons were seen. */
    @Synchronized
    fun videoId(tracking: ByteArray): CompletableFuture<String>? {
        val time = Proto.bytes(tracking, EVENT)?.let { Proto.fields(it).number(TIME) } ?: return null
        return videoIds[time] ?: CompletableFuture<String>().also { videoIds.put(time, it) }
    }
}
