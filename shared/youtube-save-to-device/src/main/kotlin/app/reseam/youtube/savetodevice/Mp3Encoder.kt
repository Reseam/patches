// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import java.io.Closeable
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer

private const val LIBRARY = "reseam_mp3"
private const val BITRATE_KBPS = 320
private const val SAMPLE_RATE = 44100

// LAME's bound on one call's output: 1.25 bytes per sample frame, plus 7200.
private const val OUTPUT_MARGIN = 7200

/** LAME at a constant 320 kbps and 44.1 kHz, fed 16-bit PCM of [channels] interleaved channels at [sampleRate]. */
internal class Mp3Encoder(sampleRate: Int, private val channels: Int) : Closeable {
    private val handle: Long
    private var buffer = ByteArray(OUTPUT_MARGIN)

    init {
        System.loadLibrary(LIBRARY)
        handle = Lame.open(sampleRate, channels, BITRATE_KBPS, SAMPLE_RATE)
        if (handle == 0L) throw IOException("LAME refused $channels channels at $sampleRate Hz")
    }

    /** Encodes the remaining bytes of the direct buffer [pcm]. */
    fun encode(pcm: ByteBuffer, output: OutputStream) {
        val capacity = pcm.remaining() / (2 * channels) * 5 / 4 + OUTPUT_MARGIN
        if (buffer.size < capacity) buffer = ByteArray(capacity)
        write(Lame.encode(handle, pcm, pcm.position(), pcm.remaining(), buffer), output)
    }

    fun flush(output: OutputStream) = write(Lame.flush(handle, buffer), output)

    override fun close() = Lame.close(handle)

    private fun write(count: Int, output: OutputStream) {
        if (count < 0) throw IOException("LAME failed with $count")
        output.write(buffer, 0, count)
    }
}

private object Lame {
    @JvmStatic external fun open(sampleRate: Int, channels: Int, bitrateKbps: Int, outputRate: Int): Long

    @JvmStatic external fun encode(handle: Long, pcm: ByteBuffer, offset: Int, size: Int, output: ByteArray): Int

    @JvmStatic external fun flush(handle: Long, output: ByteArray): Int

    @JvmStatic external fun close(handle: Long)
}
