// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import app.reseam.savetodevice.Tags
import app.reseam.savetodevice.UnsupportedFormatException
import app.reseam.savetodevice.id3Tag
import java.io.OutputStream

private const val OUTPUT_TIMEOUT_US = 10_000L

/** Decodes the audio track of [stream] with the platform's decoders and writes it as MP3, after an ID3 tag of [tags]. */
internal fun writeMp3(stream: CachedStream, output: OutputStream, tags: Tags, onProgress: (Float) -> Unit) {
    output.write(id3Tag(tags))
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(CachedStreamSource(stream))
        val formats = List(extractor.trackCount, extractor::getTrackFormat)
        val track = formats.indexOfFirst { it.mime.startsWith("audio/") }
        if (track < 0) throw UnsupportedFormatException("No container for ${formats.map { it.mime }}")
        extractor.selectTrack(track)
        val format = formats[track]
        val decoder = MediaCodec.createDecoderByType(format.mime)
        try {
            decoder.configure(format, null, null, 0)
            decoder.start()
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0
            transcode(extractor, decoder, output) { if (durationUs > 0) onProgress(it.toFloat() / durationUs) }
        } finally {
            decoder.release()
        }
    } finally {
        extractor.release()
    }
}

private val MediaFormat.mime: String
    get() = getString(MediaFormat.KEY_MIME).orEmpty()

private fun transcode(extractor: MediaExtractor, decoder: MediaCodec, output: OutputStream, onDecoded: (Long) -> Unit) {
    val info = MediaCodec.BufferInfo()
    var inputEnded = false
    var encoder: Mp3Encoder? = null
    try {
        while (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0) {
            if (!inputEnded) inputEnded = queueSample(extractor, decoder)
            val index = decoder.dequeueOutputBuffer(info, OUTPUT_TIMEOUT_US)
            if (index < 0) continue
            if (info.size > 0) {
                val mp3 = encoder ?: mp3Encoder(decoder.outputFormat).also { encoder = it }
                mp3.encode(checkNotNull(decoder.getOutputBuffer(index)), output)
                onDecoded(info.presentationTimeUs)
            }
            decoder.releaseOutputBuffer(index, false)
        }
        checkNotNull(encoder) { "The audio track decoded to nothing" }.flush(output)
    } finally {
        encoder?.close()
    }
}

/** Hands the decoder the next sample, or the end of the stream once there is none: true then. */
private fun queueSample(extractor: MediaExtractor, decoder: MediaCodec): Boolean {
    val index = decoder.dequeueInputBuffer(0)
    if (index < 0) return false
    val size = extractor.readSampleData(checkNotNull(decoder.getInputBuffer(index)), 0)
    if (size < 0) {
        decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        return true
    }
    decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
    extractor.advance()
    return false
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
