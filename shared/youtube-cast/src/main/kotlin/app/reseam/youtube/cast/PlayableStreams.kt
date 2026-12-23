// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

private const val LARGEST_SHORT_SIDE = 2160
private const val HIGHEST_AVC_LEVEL = 41
private const val HIGHEST_AV1_LEVEL = 13
private val aacCodecs = setOf("mp4a.40.2", "mp4a.40.5")
private val avc = Regex("""avc1\.[0-9a-fA-F]{4}([0-9a-fA-F]{2})""")
private val av1 = Regex("""av01\.0\.(\d{2})M\.08.*""")

/** What [device] plays of these streams: the qualities of one picture codec, and the best sound. */
internal fun CastMedia.playableStreams(device: CastDevice): List<MediaStream> {
    val (pictures, sounds) = streams.partition { it.isPicture }
    val picture = listOf(device.codec, PictureCodec.H264).map { pictures.filter(it::plays) }.firstOrNull { it.isNotEmpty() }
    val sound = sounds.maxWithOrNull(compareBy({ it.codecs in aacCodecs }, { it.channels <= 2 }, { it.bitrate }))
    return picture?.takeIf { device.hasScreen }.orEmpty() + listOfNotNull(sound)
}

// Google documents H.264 up to level 4.1 for its oldest devices, and the other two up to level 5.1. HDR is left out.
private fun PictureCodec.plays(stream: MediaStream): Boolean =
    when (this) {
        PictureCodec.H264 -> avc.matchEntire(stream.codecs)?.let { it.groupValues[1].toInt(16) <= HIGHEST_AVC_LEVEL } == true
        PictureCodec.VP9 ->
            (stream.codecs == "vp9" || stream.codecs.startsWith("vp09.00")) && minOf(stream.width, stream.height) <= LARGEST_SHORT_SIDE
        PictureCodec.AV1 -> av1.matchEntire(stream.codecs)?.let { it.groupValues[1].toInt() <= HIGHEST_AV1_LEVEL } == true
    }
