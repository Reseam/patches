// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

/** A song or video to play. Times are in milliseconds. */
internal class CastMedia(
    val id: String,
    val title: String,
    val artist: String,
    val picture: String?,
    val length: Long,
    val streams: List<MediaStream>,
)

/** One file of a video: its picture or its sound. The ranges say where its header and its index are. */
internal class MediaStream(
    val url: String,
    private val mimeType: String,
    val bitrate: Int,
    val length: Long,
    val header: LongRange,
    val index: LongRange,
    val width: Int,
    val height: Int,
    val frameRate: Int,
    val sampleRate: Int,
    val channels: Int,
) {
    val codecs: String
        get() = mimeType.substringAfter("codecs=\"").substringBefore('"')

    val container: String
        get() = mimeType.substringBefore(';')

    val isPicture: Boolean
        get() = mimeType.startsWith("video/")
}
