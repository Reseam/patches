// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PhoenixBridge")

package app.reseam.discord.phoenix

import app.reseam.bundle.Logger
import app.reseam.runtime.Export

private const val DUMP_LIMIT = 1400

// kind u8, pad u8, module u16, method u16, pad u16, call i32, args length u32
private class HostCall(val module: Int, val method: Int, val call: Int, val argsLength: Int)

private fun hostCall(frame: ByteArray): HostCall {
    val reader = WireReader(frame)
    reader.skip(2)
    val module = reader.u16()
    val method = reader.u16()
    reader.skip(2)
    return HostCall(module, method, reader.i32(), reader.count())
}

@Export
fun onInvoke(frame: ByteArray) = decoding("invoke", frame, frame.size) {
    val call = hostCall(frame)
    Logger.info { "phoenix invoke module=${call.module} method=${call.method} call=${call.call} args=${call.argsLength}B" }
}

@Export
fun onApplyOps(batch: ByteArray, length: Int) = decoding("applyOps", batch, length) {
    viewOps(batch, length).filter { it is ViewOp.Create || it.strings.isNotEmpty() }.forEach { op ->
        Logger.info { "phoenix ${op.describe()}" }
    }
}

private fun ViewOp.describe() = when (this) {
    is ViewOp.Create -> "create #$node $kind ${strings.describe()}"
    is ViewOp.Update -> "update #$node ${strings.describe()}"
}

private fun List<StringProp>.describe() = joinToString(" ") { "${it.id}=${it.value.take(48)}" }

// Runs inside Discord's bridge calls: a frame the codec cannot read is logged, not thrown.
private inline fun decoding(what: String, bytes: ByteArray, length: Int, block: () -> Unit) {
    try {
        block()
    } catch (e: RuntimeException) {
        val dump = bytes.take(minOf(length, DUMP_LIMIT)).joinToString("") { "%02x".format(it) }
        Logger.warn(e) { "phoenix $what: cannot decode $length bytes [$dump]" }
    }
}
