// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat

private const val OUTPUT_TIMEOUT_US = 10_000L

val MediaFormat.mime: String
    get() = getString(MediaFormat.KEY_MIME).orEmpty()

/** Decodes [track], which has [format], with the platform's decoder, and hands each decoded buffer to [onOutput] by its index. */
fun MediaExtractor.decode(track: Int, format: MediaFormat, onOutput: (MediaCodec, Int, MediaCodec.BufferInfo) -> Unit) {
    selectTrack(track)
    val decoder = MediaCodec.createDecoderByType(format.mime)
    try {
        decoder.configure(format, null, null, 0)
        decoder.start()
        val info = MediaCodec.BufferInfo()
        var inputEnded = false
        while (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0) {
            if (!inputEnded) inputEnded = queueSample(decoder)
            val index = decoder.dequeueOutputBuffer(info, OUTPUT_TIMEOUT_US)
            if (index < 0) continue
            if (info.size > 0) onOutput(decoder, index, info)
            decoder.releaseOutputBuffer(index, false)
        }
    } finally {
        decoder.release()
    }
}

/** Hands [decoder] the next sample, or the end of the stream once there is none: true then. */
private fun MediaExtractor.queueSample(decoder: MediaCodec): Boolean {
    val index = decoder.dequeueInputBuffer(0)
    if (index < 0) return false
    val size = readSampleData(checkNotNull(decoder.getInputBuffer(index)), 0)
    if (size < 0) {
        decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        return true
    }
    decoder.queueInputBuffer(index, 0, size, sampleTime, 0)
    advance()
    return false
}
