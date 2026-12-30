// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.colors

import android.os.Build
import android.util.TypedValue
import java.nio.ByteBuffer
import java.nio.ByteOrder

class TableColor private constructor(internal val type: Int, internal val data: Int) {
    companion object {
        fun argb(color: Int) = TableColor(TypedValue.TYPE_INT_COLOR_ARGB8, color)

        fun reference(id: Int) = TableColor(TypedValue.TYPE_REFERENCE, id)
    }
}

private enum class Chunk(val type: Int, val headerSize: Int) {
    STRING_POOL(0x0001, 28),
    TABLE(0x0002, 12),
    PACKAGE(0x0200, 288),
    TYPE(0x0201, 84),
    TYPE_SPEC(0x0202, 16),
}

private const val PACKAGE_NAME_LENGTH = 128
private const val CONFIG_SIZE = 64
private const val CONFIG_BEFORE_VERSION = 20
private const val ENTRY_HEADER_SIZE: Short = 8
private const val VALUE_SIZE: Short = 8
private const val ENTRY_SIZE = ENTRY_HEADER_SIZE + VALUE_SIZE
private const val NO_ENTRY = -1
private const val UTF8 = 0x100
private const val ENTRY_NAME = "color"

/** A compiled resource table, as `ResourceTypes.h` lays it out, with other values for the color resources of [packageName]. */
internal fun colorTable(packageName: String, colors: Map<Int, TableColor>): ByteArray {
    val first = colors.keys.first()
    val colorType = first ushr 16 and 0xFF
    val entries = colors.mapKeys { (id, _) -> id and 0xFFFF }
    val entryCount = entries.keys.max() + 1
    // Android looks a type's name up by its number, so the types before it need names too.
    val typeNames = stringPool(List(colorType) { ENTRY_NAME })
    val entryNames = stringPool(listOf(ENTRY_NAME))

    val content = typeNames + entryNames + typeSpec(colorType, entryCount) + type(colorType, entryCount, entries)
    val appPackage =
        chunk(Chunk.PACKAGE, content) {
            putInt(first ushr 24)
            packageName.padEnd(PACKAGE_NAME_LENGTH, '\u0000').forEach(::putChar)
            putInt(Chunk.PACKAGE.headerSize)
            putInt(colorType)
            putInt(Chunk.PACKAGE.headerSize + typeNames.size)
            putInt(1)
        }
    return chunk(Chunk.TABLE, stringPool(emptyList()) + appPackage) { putInt(1) }
}

private fun typeSpec(type: Int, entryCount: Int): ByteArray =
    chunk(Chunk.TYPE_SPEC, ByteArray(entryCount * Int.SIZE_BYTES)) {
        putInt(type)
        putInt(entryCount)
    }

private fun type(type: Int, entryCount: Int, entries: Map<Int, TableColor>): ByteArray {
    val order = entries.keys.withIndex().associate { (position, entry) -> entry to position }
    val offsets = buffer(entryCount * Int.SIZE_BYTES)
    repeat(entryCount) { entry -> offsets.putInt(order[entry]?.times(ENTRY_SIZE) ?: NO_ENTRY) }
    val values = buffer(entries.size * ENTRY_SIZE)
    entries.values.forEach { values.putColor(it) }

    return chunk(Chunk.TYPE, offsets.array() + values.array()) {
        putInt(type)
        putInt(entryCount)
        putInt(Chunk.TYPE.headerSize + offsets.capacity())
        putInt(CONFIG_SIZE)
        put(ByteArray(CONFIG_BEFORE_VERSION))
        // Values for the version the app runs on win over all it has.
        putInt(Build.VERSION.SDK_INT)
    }
}

private fun ByteBuffer.putColor(color: TableColor) {
    putShort(ENTRY_HEADER_SIZE)
    putShort(0)
    putInt(0)
    putShort(VALUE_SIZE)
    put(0)
    put(color.type.toByte())
    putInt(color.data)
}

private fun stringPool(strings: List<String>): ByteArray {
    val encoded = strings.map { byteArrayOf(it.length.toByte(), it.length.toByte(), *it.encodeToByteArray(), 0) }
    val offsets = buffer(strings.size * Int.SIZE_BYTES)
    encoded.fold(0) { offset, string -> offset.also(offsets::putInt) + string.size }
    val text = encoded.fold(ByteArray(0), ByteArray::plus)
    val padding = ByteArray(-text.size and Int.SIZE_BYTES - 1)

    return chunk(Chunk.STRING_POOL, offsets.array() + text + padding) {
        putInt(strings.size)
        putInt(0)
        putInt(UTF8)
        putInt(Chunk.STRING_POOL.headerSize + offsets.capacity())
    }
}

private fun chunk(chunk: Chunk, body: ByteArray, header: ByteBuffer.() -> Unit): ByteArray {
    val bytes = buffer(chunk.headerSize + body.size)
    bytes.putShort(chunk.type.toShort())
    bytes.putShort(chunk.headerSize.toShort())
    bytes.putInt(bytes.capacity())
    bytes.header()
    bytes.position(chunk.headerSize)
    bytes.put(body)
    return bytes.array()
}

private fun buffer(size: Int): ByteBuffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
