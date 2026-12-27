// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LayoutExperiments")

package app.reseam.youtube.misc

import android.net.Uri
import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto

private val experimentStateHeaders =
    setOf("X-Youtube-Cold-Config-Data", "X-Youtube-Cold-Hash-Data", "X-Youtube-Hot-Hash-Data")

// Without the state the server answers with an old end screen that covers the player controls.
private val watchPageRequests = setOf("next", "get_watch")

private fun isWatchPageRequest(url: String): Boolean = Uri.parse(url).lastPathSegment in watchPageRequests

@Export
fun removeStateHeaders(headers: MutableMap<String, String>, url: String) {
    if (!isWatchPageRequest(url)) headers.keys.removeAll(experimentStateHeaders)
}

private const val COLD_CONFIG_DATA = 1
private const val COLD_HASH = 3
private const val HOT_HASH = 5

@Export
fun withoutExperimentState(configInfo: ByteArray, url: String): ByteArray =
    if (isWatchPageRequest(url)) configInfo
    else Proto.replace(configInfo, mapOf(COLD_CONFIG_DATA to null, COLD_HASH to null, HOT_HASH to null))
