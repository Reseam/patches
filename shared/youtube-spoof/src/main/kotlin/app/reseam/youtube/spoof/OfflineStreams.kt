// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("OfflineStreams")

package app.reseam.youtube.spoof

import android.net.Uri
import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val STREAMING_DATA = 4
private const val VIDEO_DETAILS = 11
private const val OFFLINE_STATE = 14
private const val VIDEO_ID = 1
private const val ADAPTIVE_FORMATS = 3
private const val FORMAT_MIME_TYPE = 5
private const val FORMAT_OFFLINE_ELIGIBLE = 58
private const val STATE_TOKEN = 1
private const val STATE_VALIDITY = 3
private const val STATE_ACTION = 5
private const val ACTION_UNKNOWN = 0L
private const val ACTION_OK = 1L
private const val ACTION_DISABLE = 3L
private val validitySeconds = 30.days.inWholeSeconds
private val retryMilliseconds = 30.seconds.inWholeMilliseconds
private val expiryMarginMilliseconds = 30.minutes.inWholeMilliseconds
private const val REMEMBERED_VIDEOS = 32
private const val REQUEST_BYTES = 10L * 1024 * 1024

private data class Answer(val response: ByteArray?, val validUntil: Long)

private val answers = LruCache<String, Answer>(REMEMBERED_VIDEOS)

/** The offline response answered from a client with direct streams, null when none answers. */
@Export
fun replaceOfflineStreams(playerResponse: ByteArray): ByteArray? {
    val details = Proto.bytes(playerResponse, VIDEO_DETAILS)
    val videoId = details?.let { Proto.string(it, VIDEO_ID) }
    val refusal = Proto.bytes(playerResponse, OFFLINE_STATE)
    if (videoId == null || refusal == null) return null
    val answer =
        answers.get(videoId)?.takeIf { it.validUntil > System.currentTimeMillis() }
            ?: answer(videoId, refusal).also {
                synchronized(answers) { answers.put(videoId, it) }
            }
    return answer.response
}

/**
 * The offline state allowed again when the server disables a download or withholds its action, as it
 * does for free accounts; null for allowed states and the server's other actions, such as delete.
 */
@Export
fun allowRefusedState(state: ByteArray): ByteArray? =
    when (Proto.number(state, STATE_ACTION, ACTION_UNKNOWN)) {
        ACTION_UNKNOWN, ACTION_DISABLE -> allowed(state)
        else -> null
    }

/** How much of [length] to request at once: the server slows a direct stream that is requested in one large piece. */
@Export
fun requestLength(uri: Uri?, length: Long): Long =
    if (length > REQUEST_BYTES && uri != null && issuedDirectUrl(uri)) REQUEST_BYTES else length

/** The player response of a client with direct streams, null when none answers. Blocks until it arrives. */
fun directPlayerResponse(videoId: String): ByteArray? {
    val streams = fetchOfflineStreams(videoId) ?: return null
    val response = streams.playerResponse ?: return null
    return Proto.replace(response, mapOf(STREAMING_DATA to checkNotNull(Proto.bytes(streams.response, STREAMING_DATA))))
}

private fun answer(videoId: String, refusal: ByteArray): Answer {
    val streams = fetchOfflineStreams(videoId)
    if (streams == null || streams.playerResponse == null || streams.sabr != null) {
        Logger.info { "No direct offline streams for $videoId" }
        return Answer(null, System.currentTimeMillis() + retryMilliseconds)
    }
    Logger.info { "Offline streams for $videoId from ${streams.client.friendlyName}" }
    val response =
        Proto.replace(
            streams.playerResponse,
            mapOf(
                STREAMING_DATA to
                    offlineEligible(checkNotNull(Proto.bytes(streams.response, STREAMING_DATA))),
                OFFLINE_STATE to allowed(refusal),
            ),
        )
    return Answer(response, streams.expiresAt - expiryMarginMilliseconds)
}

private fun allowed(refusal: ByteArray): ByteArray =
    Proto.Writer()
        .apply {
            Proto.bytes(refusal, STATE_TOKEN)?.let { bytes(STATE_TOKEN, it) }
        }
        .number(STATE_VALIDITY, validitySeconds)
        .number(STATE_ACTION, ACTION_OK)
        .toByteArray()

private fun offlineEligible(streamingData: ByteArray): ByteArray =
    Proto.rewriteLength(streamingData) { number, format ->
        if (number != ADAPTIVE_FORMATS) format
        else format + Proto.Writer().number(FORMAT_OFFLINE_ELIGIBLE, 1).toByteArray()
    }

private enum class DownloadContainer(val setting: String, private val videoCodec: String, private val audioCodec: String) {
    MP4("mp4", "avc1", "mp4a"),
    WEBM("webm", "vp9", "opus");

    fun holds(mimeType: String): Boolean =
        mimeType.startsWith("video/$setting;") && videoCodec in mimeType ||
            mimeType.startsWith("audio/$setting;") && audioCodec in mimeType
}

/**
 * The offline response with only the adaptive formats of [format]'s container, or null to keep it: for the automatic
 * format, and when the container has no eligible video or audio where the response has some. The downloader picks
 * among the formats it gets by codec, so the others are dropped rather than made ineligible.
 */
@Export
fun withDownloadFormat(playerResponse: ByteArray, format: String): ByteArray? {
    val container = DownloadContainer.entries.firstOrNull { it.setting == format } ?: return null
    val streamingData = Proto.bytes(playerResponse, STREAMING_DATA) ?: return null
    val eligible =
        Proto.fields(streamingData)
            .filter { it.number == ADAPTIVE_FORMATS && Proto.number(checkNotNull(it.bytes), FORMAT_OFFLINE_ELIGIBLE, 0) != 0L }
            .mapNotNull { Proto.string(checkNotNull(it.bytes), FORMAT_MIME_TYPE) }
    val kept = eligible.filter(container::holds)
    if (listOf("video/", "audio/").any { kind -> eligible.any { it.startsWith(kind) } && kept.none { it.startsWith(kind) } }) {
        Logger.info { "Downloads keep their formats: the response has no ${container.name} streams to download" }
        return null
    }
    val chosen = Proto.rewriteLength(streamingData) { number, bytes ->
        bytes.takeUnless { number == ADAPTIVE_FORMATS && Proto.string(bytes, FORMAT_MIME_TYPE)?.let(container::holds) == false }
    }
    return Proto.replace(playerResponse, mapOf(STREAMING_DATA to chosen))
}
