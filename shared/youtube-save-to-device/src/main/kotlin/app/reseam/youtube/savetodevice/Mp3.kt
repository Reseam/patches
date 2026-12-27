// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.media.AudioFormat
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import app.reseam.bundle.decode
import app.reseam.bundle.mime
import app.reseam.savetodevice.Tags
import app.reseam.savetodevice.UnsupportedFormatException
import app.reseam.savetodevice.id3Tag
import java.io.OutputStream

/** Decodes the audio track of [stream] with the platform's decoders and writes it as MP3, after an ID3 tag of [tags]. */
internal fun writeMp3(stream: CachedStream, output: OutputStream, tags: Tags, onProgress: (Float) -> Unit) {
    output.write(id3Tag(tags))
    val extractor = MediaExtractor()
    var encoder: Mp3Encoder? = null
    try {
        extractor.setDataSource(CachedStreamSource(stream))
        val formats = List(extractor.trackCount, extractor::getTrackFormat)
        val track = formats.indexOfFirst { it.mime.startsWith("audio/") }
        if (track < 0) throw UnsupportedFormatException("No container for ${formats.map { it.mime }}")
        val format = formats[track]
        val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0
        extractor.decode(track, format) { decoder, index, info ->
            val mp3 = encoder ?: mp3Encoder(decoder.outputFormat).also { encoder = it }
            mp3.encode(checkNotNull(decoder.getOutputBuffer(index)), output)
            if (durationUs > 0) onProgress(info.presentationTimeUs.toFloat() / durationUs)
        }
        checkNotNull(encoder) { "The audio track decoded to nothing" }.flush(output)
    } finally {
        encoder?.close()
        extractor.release()
    }
}

private fun mp3Encoder(pcm: MediaFormat): Mp3Encoder {
    val channels = pcm.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
    val encoding =
        if (pcm.containsKey(MediaFormat.KEY_PCM_ENCODING)) pcm.getInteger(MediaFormat.KEY_PCM_ENCODING)
        else AudioFormat.ENCODING_PCM_16BIT
    if (channels !in 1..2 || encoding != AudioFormat.ENCODING_PCM_16BIT)
        throw UnsupportedFormatException("No container for audio/raw; channels=$channels; encoding=$encoding")
    return Mp3Encoder(pcm.getInteger(MediaFormat.KEY_SAMPLE_RATE), channels)
}

private class CachedStreamSource(private val stream: CachedStream) : MediaDataSource() {
    override fun getSize(): Long = stream.length

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= stream.length) return -1
        val count = minOf(size.toLong(), stream.length - position).toInt()
        stream.readFully(position, buffer, offset, count)
        return count
    }

    override fun close() = Unit
}
