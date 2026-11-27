// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix

private const val WIRE_VERSION = 1

internal enum class OpCode {
    CREATE, UPDATE, CHILDREN, DELETE, ROOT, FOCUS, SCROLL_TO, REQUEST_FRAME, MOTION, CHILD_EDITS;

    companion object {
        fun of(code: Int) = entries.getOrNull(code - 1) ?: error("unknown op $code")
    }
}

internal data class StringProp(val id: Int, val value: String)

internal sealed interface ViewOp {
    val node: Int
    val strings: List<StringProp>

    data class Create(override val node: Int, val kind: String, override val strings: List<StringProp>) : ViewOp

    data class Update(override val node: Int, override val strings: List<StringProp>) : ViewOp
}

internal fun viewOps(batch: ByteArray, length: Int): Sequence<ViewOp> = sequence {
    val reader = WireReader(batch, length)
    val version = reader.u8()
    require(version == WIRE_VERSION) { "view wire version $version" }
    while (reader.hasRemaining) {
        with(reader) {
            when (OpCode.of(u8())) {
                OpCode.CREATE -> yield(ViewOp.Create(i32(), string(u16()), stringProps()))
                OpCode.UPDATE -> yield(ViewOp.Update(i32(), stringProps()))
                OpCode.CHILDREN -> { skip(4); skipInts() }
                OpCode.DELETE, OpCode.MOTION -> skipInts()
                OpCode.ROOT -> skip(4)
                OpCode.FOCUS -> if (u8() != 0) skip(4)
                OpCode.SCROLL_TO -> { skip(4); skipValue() }
                OpCode.REQUEST_FRAME -> Unit
                OpCode.CHILD_EDITS -> { skip(4); repeat(count()) { skip(8); skipInts() } }
            }
        }
    }
}

private fun WireReader.stringProps(): List<StringProp> = buildList {
    repeat(u16()) {
        val id = u16()
        stringOrSkip()?.let { add(StringProp(id, it)) }
    }
}
