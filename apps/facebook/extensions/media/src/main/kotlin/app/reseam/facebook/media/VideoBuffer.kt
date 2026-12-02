// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoBuffer")

package app.reseam.facebook.media

import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.runtime.Export

private class Size(val startMs: Long, val rebufferMs: Long, val aheadMs: Long)

private val sizes = mapOf(
    "low" to Size(startMs = 1_000, rebufferMs = 2_000, aheadMs = 10_000),
    "medium" to Size(startMs = 2_500, rebufferMs = 5_000, aheadMs = 30_000),
    "maximum" to Size(startMs = 5_000, rebufferMs = 10_000, aheadMs = 60_000),
)

@Export external fun bufferedUs(parameters: Any): Long

@Export external fun rebuffering(parameters: Any): Boolean

@Export
fun shouldStart(decision: Boolean, parameters: Any): Boolean {
    val size = sizes[PlaybackSettings.videoBuffer.value] ?: return decision
    val targetMs = if (rebuffering(parameters)) size.rebufferMs else size.startMs
    return bufferedUs(parameters) >= targetMs * 1_000
}

@Export
fun keepLoading(decision: Boolean, parameters: Any): Boolean {
    val size = sizes[PlaybackSettings.videoBuffer.value] ?: return decision
    return bufferedUs(parameters) < size.aheadMs * 1_000
}
