// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.download

import android.media.Image
import android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import app.reseam.bundle.decode
import app.reseam.bundle.mime
import java.io.OutputStream
import kotlin.math.roundToInt

// Browsers slow a GIF down when a frame is shorter than this.
private const val SHORTEST_FRAME_US = 20_000L

/** Writes the video in [mp4] as a GIF. */
internal fun writeGif(mp4: ByteArray, output: OutputStream) {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(BytesSource(mp4))
        val track = (0 until extractor.trackCount).first { extractor.getTrackFormat(it).mime.startsWith("video/") }
        val format = extractor.getTrackFormat(track).apply { setInteger(MediaFormat.KEY_COLOR_FORMAT, COLOR_FormatYUV420Flexible) }
        var frames: GifFrames? = null
        extractor.decode(track, format) { decoder, index, info ->
            checkNotNull(decoder.getOutputImage(index)) { "The decoder gives no images" }.use { image ->
                val gif = frames ?: GifFrames(output, image, decoder.outputFormat).also { frames = it }
                gif.add(image, info.presentationTimeUs)
            }
        }
        checkNotNull(frames) { "The video has no frames" }.finish(format.getLong(MediaFormat.KEY_DURATION))
    } finally {
        extractor.release()
    }
}

/** Holds back each frame until the next one tells how long it lasts. */
private class GifFrames(output: OutputStream, first: Image, format: MediaFormat) {
    private val writer = GifWriter(output, first.cropRect.width(), first.cropRect.height())
    private val pixels = IntArray(first.cropRect.width() * first.cropRect.height())
    private val reader = YuvReader(format)
    private var startUs: Long? = null

    fun add(image: Image, timeUs: Long) {
        startUs?.let { start ->
            if (timeUs - start < SHORTEST_FRAME_US) return
            writer.add(pixels, hundredths(timeUs) - hundredths(start))
        }
        startUs = timeUs
        reader.read(image, pixels)
    }

    fun finish(durationUs: Long) {
        writer.add(pixels, (hundredths(durationUs) - hundredths(checkNotNull(startUs))).coerceAtLeast(hundredths(SHORTEST_FRAME_US)))
        writer.finish()
    }

    // Rounding the times and not the lengths keeps the whole GIF at the speed of the video.
    private fun hundredths(timeUs: Long): Int = (timeUs / 10_000.0).roundToInt()
}

/**
 * Turns decoded video frames into RGB pixels by the color standard that [format] names. This and [GifWriter] call no
 * static functions for each pixel, such as `coerceIn` or `abs`: Android looks those up on every call, which took most of the time.
 */
private class YuvReader(format: MediaFormat) {
    private val fullRange = format.names(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_FULL)
    private val hd = format.names(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
    private val red = if (hd) 0.2126 else 0.299
    private val blue = if (hd) 0.0722 else 0.114
    private val green = 1 - red - blue
    private val chroma = if (fullRange) 1.0 else 255 / 224.0
    private val black = if (fullRange) 0 else 16
    private val luma = fixed(if (fullRange) 1.0 else 255 / 219.0)
    private val vToRed = fixed(2 * (1 - red) * chroma)
    private val uToGreen = fixed(2 * blue * (1 - blue) / green * chroma)
    private val vToGreen = fixed(2 * red * (1 - red) / green * chroma)
    private val uToBlue = fixed(2 * (1 - blue) * chroma)

    fun read(image: Image, pixels: IntArray) {
        val crop = image.cropRect
        val (y, u, v) = image.planes.map(::Samples)
        var at = 0
        for (row in crop.top until crop.bottom) for (column in crop.left until crop.right) {
            val bright = (y.at(row, column) - black) * luma + (1 shl 15)
            val toBlue = u.at(row / 2, column / 2) - 128
            val toRed = v.at(row / 2, column / 2) - 128
            pixels[at++] = level(bright + toRed * vToRed) shl 16 or
                (level(bright - toBlue * uToGreen - toRed * vToGreen) shl 8) or
                level(bright + toBlue * uToBlue)
        }
    }

    /** A copy of a [plane] and its layout, since asking the image for either is slow. */
    private class Samples(plane: Image.Plane) {
        private val bytes = ByteArray(plane.buffer.remaining()).also { plane.buffer.get(it) }
        private val rowStride = plane.rowStride
        private val pixelStride = plane.pixelStride

        fun at(row: Int, column: Int): Int = bytes[row * rowStride + column * pixelStride].toInt() and 0xFF
    }

    private fun MediaFormat.names(key: String, value: Int): Boolean = containsKey(key) && getInteger(key) == value

    private fun fixed(factor: Double): Int = (factor * (1 shl 16)).roundToInt()

    private fun level(value: Int): Int {
        val level = value shr 16
        return if (level < 0) 0 else if (level > 255) 255 else level
    }
}

private class BytesSource(private val bytes: ByteArray) : MediaDataSource() {
    override fun getSize(): Long = bytes.size.toLong()

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= bytes.size) return -1
        val count = minOf(size, bytes.size - position.toInt())
        bytes.copyInto(buffer, offset, position.toInt(), position.toInt() + count)
        return count
    }

    override fun close() = Unit
}
