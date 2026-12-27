// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.download

import java.io.OutputStream

private const val COLOR_BITS = 8
private const val CLEAR = 1 shl COLOR_BITS
private const val END = CLEAR + 1
private const val MAX_CODE_BITS = 12
private const val TABLE_SIZE = 1 shl 14

/** The compression of GIF images: runs of colors seen before become codes of 9 to 12 bits. */
internal class LzwCompressor {
    private val keys = IntArray(TABLE_SIZE)
    private val codes = ShortArray(TABLE_SIZE)
    private val block = ByteArray(256)
    private lateinit var output: OutputStream
    private var blockSize = 0
    private var bits = 0
    private var bitCount = 0
    private var codeBits = 0
    private var nextCode = 0
    private var prefix = -1

    fun start(output: OutputStream) {
        this.output = output
        output.write(COLOR_BITS)
        prefix = -1
        clearTable()
        put(CLEAR)
    }

    fun write(color: Int) {
        if (prefix < 0) {
            prefix = color
            return
        }
        // Zero marks a free slot, so keys start at one.
        val key = (prefix shl COLOR_BITS or color) + 1
        var slot = key * -0x61c88647 ushr 18
        while (keys[slot] != 0) {
            if (keys[slot] == key) {
                prefix = codes[slot].toInt()
                return
            }
            slot = slot + 1 and TABLE_SIZE - 1
        }
        putPrefix()
        if (nextCode < 1 shl MAX_CODE_BITS) {
            keys[slot] = key
            codes[slot] = nextCode++.toShort()
        } else {
            put(CLEAR)
            clearTable()
        }
        prefix = color
    }

    fun finish() {
        if (prefix >= 0) putPrefix()
        put(END)
        if (bitCount > 0) putByte(bits)
        bits = 0
        bitCount = 0
        flushBlock()
        output.write(0)
    }

    private fun clearTable() {
        keys.fill(0)
        codeBits = COLOR_BITS + 1
        nextCode = END + 1
    }

    // The reader widens its codes once the table fills their range, which is one entry later than here.
    private fun putPrefix() {
        put(prefix)
        if (nextCode == 1 shl codeBits && codeBits < MAX_CODE_BITS) codeBits++
    }

    private fun put(code: Int) {
        bits = bits or (code shl bitCount)
        bitCount += codeBits
        while (bitCount >= 8) {
            putByte(bits)
            bits = bits ushr 8
            bitCount -= 8
        }
    }

    private fun putByte(value: Int) {
        block[++blockSize] = value.toByte()
        if (blockSize == 255) flushBlock()
    }

    private fun flushBlock() {
        if (blockSize == 0) return
        block[0] = blockSize.toByte()
        output.write(block, 0, blockSize + 1)
        blockSize = 0
    }
}
