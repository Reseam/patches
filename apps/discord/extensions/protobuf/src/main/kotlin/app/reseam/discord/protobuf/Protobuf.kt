// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.protobuf

import android.util.Base64
import java.io.ByteArrayOutputStream

// The top-level fields of a protobuf message, each with its value's bytes as they are on the wire.
// A length-delimited value holds only its payload.
class ProtoField(val number: Int, val type: Int, val value: ByteArray)

private const val VARINT = 0
private const val FIXED64 = 1
private const val LENGTH_DELIMITED = 2
private const val FIXED32 = 5

/** The fields of user settings, which Discord sends in base64. */
fun settingsFields(settings: String): List<ProtoField> = protoFields(Base64.decode(settings, Base64.DEFAULT))

fun List<ProtoField>.toSettings(): String = Base64.encodeToString(protoMessage(this), Base64.NO_WRAP)

fun protoFields(message: ByteArray): List<ProtoField> = buildList {
    var at = 0
    fun varint(): Long {
        var value = 0L
        var shift = 0
        while (true) {
            val byte = message[at++].toInt()
            value = value or ((byte and 0x7F).toLong() shl shift)
            if (byte and 0x80 == 0) return value
            shift += 7
        }
    }
    while (at < message.size) {
        val tag = varint()
        val type = (tag and 7).toInt()
        val start = at
        val end = when (type) {
            VARINT -> { varint(); at }
            FIXED64 -> at + 8
            LENGTH_DELIMITED -> { val length = varint().toInt(); at + length }
            FIXED32 -> at + 4
            else -> error("protobuf wire type $type is not supported")
        }
        val valueStart = if (type == LENGTH_DELIMITED) at else start
        add(ProtoField((tag ushr 3).toInt(), type, message.copyOfRange(valueStart, end)))
        at = end
    }
}

fun protoMessage(fields: List<ProtoField>): ByteArray = ByteArrayOutputStream().apply {
    for (field in fields) {
        writeVarint((field.number.toLong() shl 3) or field.type.toLong())
        if (field.type == LENGTH_DELIMITED) writeVarint(field.value.size.toLong())
        write(field.value)
    }
}.toByteArray()

fun varintField(number: Int, value: Long) = ProtoField(number, VARINT, ByteArrayOutputStream().apply { writeVarint(value) }.toByteArray())

fun stringField(number: Int, value: String) = ProtoField(number, LENGTH_DELIMITED, value.toByteArray())

fun messageField(number: Int, fields: List<ProtoField>) = ProtoField(number, LENGTH_DELIMITED, protoMessage(fields))

val ProtoField.varint: Long
    get() = value.foldIndexed(0L) { index, sum, byte -> sum or ((byte.toLong() and 0x7F) shl (7 * index)) }

private fun ByteArrayOutputStream.writeVarint(value: Long) {
    var rest = value
    while (rest >= 0x80) {
        write(((rest and 0x7F) or 0x80).toInt())
        rest = rest ushr 7
    }
    write(rest.toInt())
}
