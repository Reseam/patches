// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.deezer.savetodevice

import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.savetodevice.Tags
import app.reseam.savetodevice.coverOf
import org.json.JSONObject

private const val TIMEOUT_MS = 15_000

internal fun trackTags(trackId: String): Tags? =
    runCatching {
        val track = JSONObject(fetch("https://api.deezer.com/track/$trackId").decodeToString())
        val album = track.getJSONObject("album")
        val cover = runCatching { fetch(album.getString("cover_xl")) }.getOrNull()
        Tags(track.getString("title"), track.getJSONObject("artist").getString("name"), album.getString("title"), null, coverOf(cover))
    }.onFailure { Logger.warn(it) { "No tags for track $trackId" } }.getOrNull()

private fun fetch(url: String): ByteArray =
    openHttp(url) {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        check(responseCode == 200) { "HTTP $responseCode" }
        inputStream.use { it.readBytes() }
    }
