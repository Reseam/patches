// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.spoof

import android.os.SystemClock
import app.reseam.bundle.Logger
import app.reseam.youtube.core.debug
import java.util.concurrent.FutureTask
import java.util.concurrent.ScheduledFuture

internal class StreamRequest(
    val videoId: String,
    val headers: Map<String, String>,
    private val config: StreamConfiguration,
    val generation: Long,
    val reloadToken: String?,
    private val offline: Boolean,
) {
    val deadline = SystemClock.elapsedRealtime() + StreamingDataRequest.REQUEST_TIMEOUT_MILLISECONDS
    @Volatile private var completed: StreamingData? = null
    private val http = StreamRequestHttp(headers)
    private val clientStreams = ClientStreams(videoId, reloadToken, config, offline, http)
    @Volatile var timeout: ScheduledFuture<*>? = null
    val task: FutureTask<StreamingData?> =
        object : FutureTask<StreamingData?>({ fetch().also { completed = it } }) {
            override fun done() {
                timeout?.cancel(false)
            }
        }

    val isExpired: Boolean
        get() {
            val now = SystemClock.elapsedRealtime()
            return if (!task.isDone) deadline <= now
            else task.isCancelled || completed?.isFresh != true
        }

    fun cancel() {
        task.cancel(true)
        StreamingDataRequest.executor.remove(task)
        http.cancel()
    }

    private fun fetch(): StreamingData? {
        val visitor = headers[StreamingDataRequest.VISITOR_ID_HEADER]
        for ((index, client) in config.clients.withIndex()) {
            when {
                offline && client.sabr -> continue
                client.usesWebPlayer && !client.sabr && visitor.isNullOrEmpty() -> continue
                FreshVisitors.exhausted(client) -> {
                    Logger.info { "Skipping ${client.friendlyName}: it cuts off its streams for fresh visitors too" }
                    continue
                }
                client.requiresAccount && StreamingDataRequest.authorization == null -> {
                    Logger.info { "Skipping ${client.friendlyName} without a signed-in account" }
                    continue
                }
            }
            if (client.native) {
                if (!NativeTokens.available(deadline)) {
                    Logger.info { "Skipping Android: the token server cannot supply DroidGuard tokens" }
                    continue
                }
                Logger.debug { "Native playback with a server integrity token for $videoId" }
                SessionToken.nativePlaybackStarted()
                return StreamingData(client)
            }
            // The preferred client is also the slowest to start (web runtime, TV profile), so each attempt gets half
            // of the remaining time and the last gets all of it.
            val share = if (index == config.clients.lastIndex) 1 else 2
            val attemptDeadline = SystemClock.elapsedRealtime() + remaining(deadline) / share
            try {
                clientStreams.streams(client, visitor, attemptDeadline)?.let {
                    return it
                }
            } catch (exception: Exception) {
                if (exception.isInterruption) {
                    Thread.currentThread().interrupt()
                    throw exception
                }
                Logger.info(exception) { "Spoof client $client failed for $videoId" }
            }
        }
        Logger.error { "No compatible client streams for $videoId" }
        return null
    }
}
