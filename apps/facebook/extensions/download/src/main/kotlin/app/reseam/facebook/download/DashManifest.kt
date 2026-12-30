// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.download

import android.media.MediaCodecList
import android.media.MediaFormat
import app.reseam.bundle.Logger
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import org.xml.sax.InputSource

/** The best video stream this phone can play, and the audio that goes with it if the video has any. */
internal class DashStreams(val video: DashStream, val audio: DashStream?)

internal class DashStream(val url: String, private val representation: Element) {
    val set = representation.parentNode as Element
    val isAudio = attribute("mimeType").startsWith("audio")
    val codec = attribute("codecs")
    val width = attribute("width").toIntOrNull() ?: 0
    val height = attribute("height").toIntOrNull() ?: 0
    val pixels = width * height
    val bitrate = attribute("bandwidth").toLongOrNull() ?: 0

    // What the streams of a set share is said once, on the set.
    private fun attribute(name: String): String = representation.getAttribute(name).ifEmpty { set.getAttribute(name) }
}

// Video codecs by the start of their name in a manifest, the ones more players know first.
private val VIDEO_CODECS =
    listOf(
        "avc1" to MediaFormat.MIMETYPE_VIDEO_AVC,
        "hvc1" to MediaFormat.MIMETYPE_VIDEO_HEVC,
        "hev1" to MediaFormat.MIMETYPE_VIDEO_HEVC,
        "vp09" to MediaFormat.MIMETYPE_VIDEO_VP9,
        "av01" to MediaFormat.MIMETYPE_VIDEO_AV1,
    )

private val decoders by lazy { MediaCodecList(MediaCodecList.REGULAR_CODECS) }

/** Null when [manifest] has no video this phone can play, or one whose audio it can't. */
internal fun dashStreams(manifest: String): DashStreams? {
    val streams =
        runCatching { streams(manifest) }
            .onFailure { Logger.warn(it) { "Reading a video's manifest failed" } }
            .getOrNull() ?: return null
    val (audio, video) = streams.partition(DashStream::isAudio)
    val bestVideo = video.filter(::playsVideo).maxWithOrNull(compareBy({ it.pixels }, { -codecRank(it) }, { it.bitrate })) ?: return null
    if (audio.isEmpty()) return DashStreams(bestVideo, null)
    // Each language has a set of its own.
    val bestAudio = audio.filter { it.set === audio.first().set && playsAudio(it) }.maxByOrNull { it.bitrate } ?: return null
    return DashStreams(bestVideo, bestAudio)
}

private fun streams(manifest: String): List<DashStream> =
    DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(InputSource(StringReader(manifest)))
        .getElementsByTagName("Representation")
        .elements()
        .mapNotNull { stream -> stream.getElementsByTagName("BaseURL").elements().firstOrNull()?.let { DashStream(it.textContent.trim(), stream) } }

private fun NodeList.elements(): List<Element> = List(length) { item(it) as Element }

private fun codecRank(stream: DashStream): Int = VIDEO_CODECS.indexOfFirst { stream.codec.startsWith(it.first) }

private fun playsVideo(stream: DashStream): Boolean {
    val type = VIDEO_CODECS.getOrNull(codecRank(stream))?.second ?: return false
    return plays(MediaFormat.createVideoFormat(type, stream.width, stream.height))
}

// The last part of the name is the AAC profile, which older phones lack for xHE-AAC.
private fun playsAudio(stream: DashStream): Boolean {
    if (!stream.codec.startsWith("mp4a")) return false
    val profile = stream.codec.substringAfterLast('.').toIntOrNull() ?: return false
    val format = MediaFormat()
    format.setString(MediaFormat.KEY_MIME, MediaFormat.MIMETYPE_AUDIO_AAC)
    format.setInteger(MediaFormat.KEY_PROFILE, profile)
    return plays(format)
}

private fun plays(format: MediaFormat): Boolean = decoders.findDecoderForFormat(format) != null
