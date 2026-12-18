// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.download

import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

private fun boxType(name: String) = name.fold(0) { type, char -> type shl 8 or char.code }

private val CONTAINERS = setOf("moov", "trak", "mdia", "minf", "stbl").map(::boxType).toSet()
private val COMPOSITION_OFFSETS = boxType("ctts")

/**
 * Saves one of X's GIFs, a small MP4. X's GIF muxer sets flags in each `ctts` box, where ISO/IEC
 * 14496-12 allows none, and Android's MP4 extractor rejects the whole file over them: galleries
 * that rely on it show no preview and can't play it.
 */
internal fun copyGif(input: InputStream, output: OutputStream) {
    val mp4 = input.readBytes()
    clearCompositionFlags(ByteBuffer.wrap(mp4), 0, mp4.size)
    output.write(mp4)
}

private fun clearCompositionFlags(mp4: ByteBuffer, start: Int, end: Int) {
    var at = start
    while (at + 8 <= end) {
        val size = mp4.getInt(at).toUInt().toLong()
        val header = if (size == 1L) 16 else 8
        val boxEnd = when (size) {
            0L -> end
            1L -> at + mp4.getLong(at + 8).toInt()
            else -> at + size.toInt()
        }
        if (boxEnd <= at) return
        when (mp4.getInt(at + 4)) {
            in CONTAINERS -> clearCompositionFlags(mp4, at + header, boxEnd)
            COMPOSITION_OFFSETS -> repeat(3) { mp4.put(at + header + 1 + it, 0) }
        }
        at = boxEnd
    }
}
