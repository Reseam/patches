// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Speeds")

package app.reseam.tiktok.playback

import android.view.ViewGroup
import android.widget.TextView
import app.reseam.runtime.Export
import app.reseam.tiktok.settings.PlaybackSettings

private val MORE = listOf(0.8f, 1.2f, 2.5f, 3f)

@Export fun hold(): Float = PlaybackSettings.holdSpeed.value.toFloat()

@Export fun withMore(speeds: List<Float>): List<Float> = (speeds + MORE).distinct().sorted()

@Export
fun withMoreFastestFirst(speeds: List<Float>): List<Float> = withMore(speeds).asReversed()

@Export fun normalPosition(speeds: List<Float>): Int = withMoreFastestFirst(speeds).indexOf(1f)

@Export
fun name(speed: Float, tiktokName: String): String =
    if (speed in MORE) "${speed.toString().removeSuffix(".0")}x" else tiktokName

/** Writes the hold speed where TikTok shows 2x. */
@Export
fun nameHold(label: ViewGroup) {
    (label.getChildAt(0) as TextView).text = "${PlaybackSettings.holdSpeed.value}x"
}
