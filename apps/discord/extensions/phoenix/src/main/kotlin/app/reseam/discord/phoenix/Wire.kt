// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal enum class Tag {
    NULL, FALSE, TRUE, I32, I64, F64, STRING, ARRAY, RECORD, RECT, MAP, WORDS, WORDS_PATCH;

    companion object {
        fun of(tag: Int) = entries.getOrNull(tag) ?: error("unknown tag $tag")
    }
}

// Discord reuses the buffer across batches, so bytes past `length` are stale.
internal class WireReader(bytes: ByteArray, length: Int = bytes.size) {
    private val buffer = ByteBuffer.wrap(bytes, 0, length).order(ByteOrder.LITTLE_ENDIAN)

    val hasRemaining get() = buffer.hasRemaining()

    fun u8() = buffer.get().toInt() and 0xff

    fun u16() = buffer.short.toInt() and 0xffff

    fun i32() = buffer.int

    fun count() = buffer.int.also { require(it >= 0) { "count $it out of range" } }

    fun skip(bytes: Int) {
        buffer.position(buffer.position() + bytes)
    }

    fun skipInts() = skip(Int.SIZE_BYTES * count())

    fun string(length: Int) = String(ByteArray(length).also(buffer::get), Charsets.UTF_8)

    fun stringOrSkip(): String? {
        val tag = Tag.of(u8())
        if (tag == Tag.STRING) return string(count())
        skip(tag)
        return null
    }

    fun skipValue() = skip(Tag.of(u8()))

    private fun skip(tag: Tag) {
        when (tag) {
            Tag.NULL, Tag.FALSE, Tag.TRUE -> Unit
            Tag.I32 -> skip(4)
            Tag.I64, Tag.F64 -> skip(8)
            Tag.STRING -> skip(count())
            Tag.ARRAY -> repeat(count()) { skipValue() }
            Tag.RECORD -> repeat(count()) { skip(2); skipValue() }
            Tag.RECT -> skip(16)
            Tag.MAP -> repeat(count()) { skip(count()); skipValue() }
            Tag.WORDS -> skipInts()
            Tag.WORDS_PATCH -> { skip(4); skip(6 * u16()) }
        }
    }
}
