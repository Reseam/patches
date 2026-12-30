// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.SONG_CHANNEL
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string
import app.reseam.youtube.spoof.directPlayerResponse

private const val STREAMING_DATA = 4
private const val ADAPTIVE_FORMAT = 3
private const val VIDEO_DETAILS = 11
private const val DETAILS_TITLE = 15
private const val DETAILS_SECONDS = 16
private const val DETAILS_THUMBNAIL = 25
private const val DETAILS_AUTHOR = 33
private const val THUMBNAIL_IMAGES = 1
private const val IMAGE_URL = 1

private const val FORMAT_URL = 2
private const val FORMAT_MIME_TYPE = 5
private const val FORMAT_BITRATE = 6
private const val FORMAT_WIDTH = 7
private const val FORMAT_HEIGHT = 8
private const val FORMAT_HEADER = 9
private const val FORMAT_INDEX = 10
private const val FORMAT_LENGTH = 12
private const val FORMAT_FRAME_RATE = 25
private const val FORMAT_AUDIO_TRACK = 28
private const val FORMAT_COLOR = 33
private const val FORMAT_SAMPLE_RATE = 45
private const val FORMAT_CHANNELS = 46
private const val RANGE_START = 3
private const val RANGE_END = 4
private const val AUDIO_TRACK_DEFAULT = 6
private const val COLOR_TRANSFER = 2
private val hdrTransfers = setOf(16L, 18L)

/** The video with links to its streams, null when no client gives those out. Blocks until they arrive. */
internal fun castMedia(videoId: String): CastMedia? {
    val response = Proto.fields(directPlayerResponse(videoId) ?: return null)
    val details = Proto.fields(checkNotNull(response.bytes(VIDEO_DETAILS)))
    val author = details.string(DETAILS_AUTHOR).orEmpty()
    val streams =
        Proto.fields(checkNotNull(response.bytes(STREAMING_DATA)))
            .filter { it.number == ADAPTIVE_FORMAT }
            .mapNotNull { mediaStream(Proto.fields(checkNotNull(it.bytes))) }
            .filter { it.height == 0 || !author.endsWith(SONG_CHANNEL) }
    if (streams.none { it.height == 0 }) return null
    return CastMedia(
        id = videoId,
        title = details.string(DETAILS_TITLE).orEmpty(),
        artist = author.removeSuffix(SONG_CHANNEL),
        picture = details.bytes(DETAILS_THUMBNAIL)?.let(Proto::fields)?.bytes(THUMBNAIL_IMAGES)?.let { Proto.string(it, IMAGE_URL) },
        length = checkNotNull(details.number(DETAILS_SECONDS)) * 1000,
        streams = streams,
    )
}

/** Null for a dubbed track, for HDR, which nothing here tells the device about, and for a live stream, which has no index. */
private fun mediaStream(format: List<Proto.Field>): MediaStream? {
    val dubbed = format.bytes(FORMAT_AUDIO_TRACK)?.let { Proto.number(it, AUDIO_TRACK_DEFAULT, 0) } == 0L
    val hdr = format.bytes(FORMAT_COLOR)?.let { Proto.number(it, COLOR_TRANSFER, 0) } in hdrTransfers
    if (dubbed || hdr) return null
    return MediaStream(
        url = format.string(FORMAT_URL) ?: return null,
        mimeType = checkNotNull(format.string(FORMAT_MIME_TYPE)),
        bitrate = format.int(FORMAT_BITRATE),
        length = format.number(FORMAT_LENGTH) ?: return null,
        header = format.range(FORMAT_HEADER) ?: return null,
        index = format.range(FORMAT_INDEX) ?: return null,
        width = format.int(FORMAT_WIDTH),
        height = format.int(FORMAT_HEIGHT),
        frameRate = format.int(FORMAT_FRAME_RATE),
        sampleRate = format.int(FORMAT_SAMPLE_RATE),
        channels = format.int(FORMAT_CHANNELS),
    )
}

private fun List<Proto.Field>.int(number: Int): Int = number(number)?.toInt() ?: 0

private fun List<Proto.Field>.range(number: Int): LongRange? =
    bytes(number)?.let(Proto::fields)?.let { (it.number(RANGE_START) ?: 0)..(it.number(RANGE_END) ?: return null) }
