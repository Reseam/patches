// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShortsLiveStreams")

package app.reseam.youtube.shorts

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.settings.ShortsSettings

private const val SHORT = 2
private val SHORT_ENDPOINT = listOf(1, Endpoints.REEL_WATCH)
private const val VIDEO_TYPE = 31
private const val LIVE = 4L
private const val LIVE_PREVIEW = 7L

private var last: Pair<Any, Any>? = null

@Export external fun responseBytes(response: Any): ByteArray

@Export external fun parseResponse(bytes: ByteArray): Any

/** The app reads the response's lists one at a time, so the last answer is kept. */
@Export
@Synchronized
fun withoutLiveStreams(response: Any): Any {
    if (!ShortsSettings.hideShortsLivePreview.value) return response
    last?.let { (original, filtered) -> if (response === original || response === filtered) return filtered }
    val bytes = responseBytes(response)
    val filtered = Proto.rewriteLength(bytes) { number, value -> value.takeUnless { number == SHORT && isLiveStream(value) } }
    // Only live streams follow a live stream opened from search; without them the player would load forever.
    val result = if (filtered === bytes || Proto.bytes(filtered, SHORT) == null) response else parseResponse(filtered)
    last = response to result
    return result
}

private fun isLiveStream(short: ByteArray): Boolean =
    ProtoTree.bytesAt(short, SHORT_ENDPOINT)?.let { Proto.number(it, VIDEO_TYPE, 0) } in listOf(LIVE, LIVE_PREVIEW)
