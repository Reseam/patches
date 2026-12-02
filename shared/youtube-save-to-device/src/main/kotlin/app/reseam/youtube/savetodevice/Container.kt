// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import java.io.IOException

internal class UnsupportedFormatException(formats: List<String>) : IOException("No container for $formats")

internal enum class Container(val subtype: String, private val audioExtension: String, private val holdsVideo: Boolean = true) {
    MP4("mp4", "m4a"),
    WEBM("webm", "webm"),
    MP3("mpeg", "mp3", holdsVideo = false);

    fun mimeType(audioOnly: Boolean): String = (if (audioOnly || !holdsVideo) "audio/" else "video/") + subtype

    fun extension(audioOnly: Boolean): String = if (audioOnly || !holdsVideo) audioExtension else subtype

    companion object {
        // WebM holds only WebM streams; MP4 holds any mix, a WebM stream's track rewritten as an MP4 track.
        fun of(streams: List<SavedStream>): Container {
            val subtypes = streams.map { it.mimeType.substringAfter('/') }.toSet()
            return when {
                subtypes == setOf(WEBM.subtype) -> WEBM
                subtypes.all { it == MP4.subtype || it == WEBM.subtype } -> MP4
                else -> throw UnsupportedFormatException(streams.map(SavedStream::mimeType))
            }
        }
    }
}
