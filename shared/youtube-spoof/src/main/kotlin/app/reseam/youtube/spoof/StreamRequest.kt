// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.spoof

import android.net.Uri
import android.os.SystemClock
import app.reseam.bundle.Logger
import app.reseam.youtube.core.debug
import app.reseam.youtube.web.WebPlayer
import java.io.IOException
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.FutureTask
import java.util.concurrent.ScheduledFuture
import kotlin.time.Duration.Companion.minutes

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
                streams(client, visitor, attemptDeadline)?.let {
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

    // A cut-off visitor stays cut off, so the client tries freshly issued ones and keeps the one that is served. A client
    // that cuts off every one is passed over for a while, rather than costing each video the same requests.
    private fun streams(client: ClientType, appVisitor: String?, attemptDeadline: Long): StreamingData? {
        var visitor = FreshVisitors.of(client) ?: appVisitor
        for (fresh in FRESH_VISITOR_TRIES downTo 0) {
            try {
                return attempt(client, visitor, attemptDeadline).also {
                    if (it != null && visitor != appVisitor) FreshVisitors.keep(client, visitor)
                }
            } catch (_: StreamsCutOff) {
                Logger.info { "Spoof client $client cuts off its streams for this visitor" }
                FreshVisitors.forget(client)
                if (fresh > 0) visitor = freshVisitor(client, attemptDeadline) ?: return null
            }
        }
        FreshVisitors.exhaust(client)
        return null
    }

    private fun freshVisitor(client: ClientType, attemptDeadline: Long): String? {
        val json = innertubeBody(client, videoId, null, localeFor(client), null, null, null)
        return parsePlayerResponse(http.send(client, json, null, null, true, attemptDeadline)).visitorData
    }

    private fun attempt(
        client: ClientType,
        visitor: String?,
        attemptDeadline: Long,
    ): StreamingData? {
        return (if (client.usesWebPlayer) WebPlayer.open(attemptDeadline) else null).use { web ->
            val attestation =
                when (client) {
                    ClientType.WEB -> checkNotNull(web).attest(videoId)
                    ClientType.TV, ClientType.SAMSUNG_TV ->
                        WebPlayer.Attestation(
                            TvProfile.get(client.userAgent, remaining(attemptDeadline)),
                            "",
                            Long.MAX_VALUE,
                            UUID.randomUUID().toString(),
                        )
                    else -> null
                }
            val locale = localeFor(client)
            attestation?.client?.apply {
                put("hl", locale.language)
                if (locale.country.isNotEmpty()) put("gl", locale.country)
            }
            val response = send(client, visitor, web, attestation, attemptDeadline)
            remaining(attemptDeadline)
            val parsed = parsePlayerResponse(response).withoutUnplayableFormats()
            val streamingData = parsed.streamingData
            if (parsed.status != PLAYER_STATUS_OK || streamingData == null) {
                Logger.info {
                    "Spoof client $client has no playable response, status ${parsed.status}" +
                        (parsed.reason?.let { ": $it" } ?: "")
                }
                return null
            }
            if (client.sabr) {
                val sabr =
                    resolveSabrData(
                        videoId,
                        client,
                        parsed,
                        checkNotNull(web),
                        checkNotNull(attestation),
                    )
                remaining(attemptDeadline)
                return StreamingData(sabr, if (offline) response else null)
            }
            val resolved = resolveStreams(streamingData, visitor, web)
            val streams = if (config.preferAvc) preferMultipleAvcQualities(resolved) else resolved
            remaining(attemptDeadline)
            if (!hasAdaptiveStreams(streams)) {
                Logger.info { "Spoof client $client has no resolved adaptive audio/video pair" }
                return null
            }
            if (!servesInFull(streams, attemptDeadline)) throw StreamsCutOff()
            Logger.debug { "Built stream response for $videoId using ${client.friendlyName}" }
            return StreamingData(streams, client, if (offline) response else null)
        }
    }

    // For some visitors the server sends only the first part of a direct stream and refuses the rest without an
    // attestation: playback stalls there, and a download would be stored cut short.
    private fun servesInFull(streamingData: ByteArray, attemptDeadline: Long): Boolean {
        val (stream, length) =
            streamUrls(streamingData)
                .map { Uri.parse(it.url) }
                .mapNotNull { uri -> streamLength(uri)?.let { uri to it } }
                .maxByOrNull { (_, length) -> length } ?: return !offline
        return http.servesLastByte(stream, length, attemptDeadline)
    }

    private fun localeFor(client: ClientType): Locale =
        config.locale.takeUnless { client.multiAudioTracks } ?: Locale.getDefault()

    private fun send(
        client: ClientType,
        visitor: String?,
        web: WebPlayer.Session?,
        attestation: WebPlayer.Attestation?,
        attemptDeadline: Long,
    ): ByteArray {
        val json = innertubeBody(client, videoId, visitor, localeFor(client), web, attestation, reloadToken)
        if (client == ClientType.WEB) {
            val response = checkNotNull(web).player(json, checkNotNull(attestation).client)
            if (response.size > MAX_RESPONSE_BYTES)
                throw IOException("Player response is too large")
            return response
        }
        return http.send(client, json, visitor, attestation, client.sabr || offline, attemptDeadline)
    }
}

private const val FRESH_VISITOR_TRIES = 2
private val exhaustedMilliseconds = 10.minutes.inWholeMilliseconds

private class StreamsCutOff : IOException("Streams are cut off for this visitor")

private object FreshVisitors {
    private val byClient = ConcurrentHashMap<ClientType, String>()
    private val exhaustedUntil = ConcurrentHashMap<ClientType, Long>()

    fun of(client: ClientType): String? = byClient[client]

    fun exhausted(client: ClientType): Boolean = (exhaustedUntil[client] ?: 0) > SystemClock.elapsedRealtime()

    fun exhaust(client: ClientType) {
        exhaustedUntil[client] = SystemClock.elapsedRealtime() + exhaustedMilliseconds
    }

    fun keep(client: ClientType, visitor: String?) {
        if (visitor != null) byClient[client] = visitor
    }

    fun forget(client: ClientType) {
        byClient.remove(client)
    }
}
