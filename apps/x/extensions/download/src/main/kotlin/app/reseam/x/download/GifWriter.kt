// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.download

import java.io.OutputStream

private const val TRANSPARENT = 255

// Video compression makes still pixels waver by a few levels. Redrawing those would only add size and flicker.
private const val TOLERANCE = 6

/** Writes a GIF of [width] by [height] pixels that loops forever. Frames hold only the pixels that changed. */
internal class GifWriter(private val output: OutputStream, private val width: Int, private val height: Int) {
    private val shown = IntArray(width * height)
    private val indexes = ByteArray(width * height)
    private val palette = GifPalette()
    private val compressor = LzwCompressor()
    private var empty = true

    init {
        output.write("GIF89a".toByteArray())
        writeShort(width)
        writeShort(height)
        output.write(byteArrayOf(0x70, 0, 0))
        output.write(byteArrayOf(0x21, 0xFF.toByte(), 11))
        output.write("NETSCAPE2.0".toByteArray())
        output.write(byteArrayOf(3, 1, 0, 0, 0))
    }

    /** Adds a frame of RGB [pixels], shown for [hundredths] of a second. */
    fun add(pixels: IntArray, hundredths: Int) {
        var left = width
        var top = height
        var right = 0
        var bottom = 0
        palette.clear()
        for (y in 0 until height) for (x in 0 until width) {
            val at = y * width + x
            val changed = empty || differs(pixels[at], shown[at])
            indexes[at] = if (changed) 0 else TRANSPARENT.toByte()
            if (!changed) continue
            shown[at] = pixels[at]
            palette.count(pixels[at])
            if (x < left) left = x
            if (x >= right) right = x + 1
            if (y < top) top = y
            bottom = y + 1
        }
        empty = false
        if (right == 0) {
            left = 0
            top = 0
            right = 1
            bottom = 1
        }
        palette.build(TRANSPARENT)

        // Keep this frame under the next one, with one color see-through.
        output.write(byteArrayOf(0x21, 0xF9.toByte(), 4, 0b101))
        writeShort(hundredths)
        output.write(byteArrayOf(TRANSPARENT.toByte(), 0, 0x2C))
        for (value in intArrayOf(left, top, right - left, bottom - top)) writeShort(value)
        output.write(0x87)
        palette.writeTo(output)
        compressor.start(output)
        for (y in top until bottom) for (at in y * width + left until y * width + right) {
            compressor.write(if (indexes[at].toInt() == 0) palette.indexOf(shown[at]) else TRANSPARENT)
        }
        compressor.finish()
    }

    fun finish() = output.write(0x3B)

    private fun differs(a: Int, b: Int): Boolean =
        (a shr 16 and 0xFF) - (b shr 16 and 0xFF) !in -TOLERANCE..TOLERANCE ||
            (a shr 8 and 0xFF) - (b shr 8 and 0xFF) !in -TOLERANCE..TOLERANCE ||
            (a and 0xFF) - (b and 0xFF) !in -TOLERANCE..TOLERANCE

    private fun writeShort(value: Int) {
        output.write(value)
        output.write(value shr 8)
    }
}

/** The colors that stand for all counted ones with the least error, found by splitting the most varied group again and again. */
internal class GifPalette {
    private class Group(val from: Int, val to: Int, val channel: Int, val mean: Double, val error: Double)

    // Colors are counted by the top 6 bits of each channel.
    private val counts = IntArray(1 shl 18)
    private val sums = Array(3) { IntArray(1 shl 18) }
    private val indexes = ByteArray(1 shl 18)
    private var used = IntArray(1 shl 12)
    private var usedCount = 0
    private val colors = ByteArray(256 * 3)

    fun clear() {
        for (at in 0 until usedCount) {
            counts[used[at]] = 0
            for (sum in sums) sum[used[at]] = 0
        }
        usedCount = 0
    }

    fun count(color: Int) {
        val key = key(color)
        if (counts[key]++ == 0) {
            if (usedCount == used.size) used = used.copyOf(usedCount * 2)
            used[usedCount++] = key
        }
        for (channel in 0..2) sums[channel][key] += color shr (16 - 8 * channel) and 0xFF
    }

    fun build(size: Int) {
        colors.fill(0)
        if (usedCount == 0) return
        val groups = mutableListOf(group(0, usedCount))
        while (groups.size < size) {
            val widest = groups.maxBy { it.error }
            if (widest.error < 1) break
            val middle = partition(widest)
            groups[groups.indexOf(widest)] = group(widest.from, middle)
            groups += group(middle, widest.to)
        }
        groups.forEachIndexed { index, group ->
            val total = (group.from until group.to).sumOf { counts[used[it]].toLong() }
            for (channel in 0..2) {
                val sum = (group.from until group.to).sumOf { sums[channel][used[it]].toLong() }
                colors[index * 3 + channel] = ((sum + total / 2) / total).toByte()
            }
            for (at in group.from until group.to) indexes[used[at]] = index.toByte()
        }
    }

    fun indexOf(color: Int): Int = indexes[key(color)].toInt() and 0xFF

    fun writeTo(output: OutputStream) = output.write(colors)

    private fun key(color: Int): Int = (color shr 6 and 0x3F000) or (color shr 4 and 0xFC0) or (color shr 2 and 0x3F)

    private fun level(key: Int, channel: Int): Double = sums[channel][key].toDouble() / counts[key]

    private fun group(from: Int, to: Int): Group {
        var channel = 0
        var mean = 0.0
        var spread = -1.0
        var error = 0.0
        for (candidate in 0..2) {
            var weight = 0.0
            var sum = 0.0
            var squares = 0.0
            for (at in from until to) {
                val count = counts[used[at]]
                val level = level(used[at], candidate)
                weight += count
                sum += count * level
                squares += count * level * level
            }
            val variance = squares - sum * sum / weight
            if (to - from > 1) error += variance
            if (variance > spread) {
                spread = variance
                channel = candidate
                mean = sum / weight
            }
        }
        return Group(from, to, channel, mean, error)
    }

    /** Puts the colors of [group] up to its mean first, and returns where the others start. */
    private fun partition(group: Group): Int {
        var low = group.from
        var high = group.to
        while (low < high) {
            if (level(used[low], group.channel) <= group.mean) low++
            else {
                val key = used[low]
                used[low] = used[--high]
                used[high] = key
            }
        }
        return low
    }
}
