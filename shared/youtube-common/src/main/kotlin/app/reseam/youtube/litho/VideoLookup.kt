// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import app.reseam.bundle.Logger
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

private const val CACHED_VIDEOS = 300

/** Asks for something about each video once, and again after a failure. A card that needs it renders without it, and again when it arrives. */
class VideoLookup<T : Any>(private val name: String, private val fetch: (String) -> T?) {
    private val threads = Executors.newFixedThreadPool(4) { Thread(it, "Reseam-$name").apply { isDaemon = true } }
    private val found =
        object : LinkedHashMap<String, CompletableFuture<T?>>(CACHED_VIDEOS, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CompletableFuture<T?>>) = size > CACHED_VIDEOS
        }

    operator fun get(videoId: String): T? =
        synchronized(found) {
            found.getOrPut(videoId) {
                CompletableFuture.supplyAsync({ fetch(videoId) }, threads).exceptionally {
                    Logger.error(it) { "$name lookup failed for $videoId" }
                    synchronized(found) { found.remove(videoId) }
                    null
                }
            }
        }.valueOrRenderLater()
}
