// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoQuality")

package app.reseam.facebook.media

import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.runtime.Export

private val labels = listOf("2160p", "1440p", "1080p", "720p", "540p", "480p", "360p", "240p")

// A cap tries its own label first, then each lower one, so a video without it still gets the closest below.
private fun preferred(choice: String): List<String> = when (choice) {
    "highest" -> labels
    "lowest" -> labels.reversed()
    else -> labels.dropWhile { it != choice }
}

@Export
fun apply(evaluator: Any) {
    val choice = PlaybackSettings.defaultQuality.value
    if (choice == "default") return
    preferred(choice).forEach { label ->
        pick(evaluator, label)
        if (picked(evaluator) != null) return
    }
}

@Export
external fun pick(evaluator: Any, label: String)

@Export
external fun picked(evaluator: Any): String?
