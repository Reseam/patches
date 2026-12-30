// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.playback

import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string
import java.util.concurrent.ConcurrentHashMap

// PlayerResponse.videoDetails.
private const val DETAILS_ID = 1
private const val DETAILS_IS_CRAWLABLE = 22
private const val DETAILS_IS_PRIVATE = 37

/** The videos opened so far that everyone can find: neither private nor unlisted, whose ID is all it takes to watch them. */
object PublicVideos {
    private val ids: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Export
    @JvmStatic
    fun onVideoDetails(details: ByteArray) {
        val fields = Proto.fields(details)
        if (fields.number(DETAILS_IS_CRAWLABLE) == 1L && fields.number(DETAILS_IS_PRIVATE) != 1L) fields.string(DETAILS_ID)?.let(ids::add)
    }

    operator fun contains(videoId: String) = videoId in ids
}
