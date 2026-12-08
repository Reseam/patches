// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.spoof

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

private const val MEDIA_HEADER = 20L
private const val MEDIA_END = 22L
private const val SABR_SEEK = 45L
internal const val RELOAD_PLAYER_RESPONSE = 46
internal const val CONTEXT_UPDATE = 57
internal const val STREAM_PROTECTION_STATUS = 58
internal const val CONTEXT_SENDING_POLICY = 59
private val controlTypes =
    setOf(
        RELOAD_PLAYER_RESPONSE.toLong(),
        CONTEXT_UPDATE.toLong(),
        STREAM_PROTECTION_STATUS.toLong(),
        CONTEXT_SENDING_POLICY.toLong(),
    )

private enum class Order {
    // Before the response's first segment.
    WAITING,
    // The first segment's parts, held until it is known whether a seek follows them.
    HOLDING,
    // A seek that followed the first segment's parts.
    SEEKING,
    PASSING,
}

// Control payloads are copied. TV's server can send a seek after the first segment of a response (at
// startup and after seeking in live streams), where the app's own client gets it first. Applied after
// media, the seek clears the player's sample queues mid-segment, and the rest of that segment arrives
// without its format. The seek is moved in front of the segment, the order the app's client gets.
internal class SabrResponse(private val controls: (Int, ByteArray) -> Unit) {
    private sealed interface State {
        data object Type : State

        data class Length(val type: Long) : State

        class Payload(val type: Long, var remaining: Long, val bytes: ByteArray?) : State
    }

    private var state: State = State.Type
    private val header = ByteArray(5)
    private var headerSize = 0
    private var order = Order.WAITING
    private val held = ByteArrayOutputStream()
    private val seek = ByteArrayOutputStream()

    /** Returns the chunk the player gets in place of [original], or null to keep it. */
    @Synchronized
    fun read(original: ByteBuffer): ByteBuffer? {
        val chunk = Chunk(original.duplicate(), if (order == Order.PASSING) null else ByteArrayOutputStream())
        val buffer = chunk.buffer
        while (buffer.hasRemaining()) {
            val partStart = buffer.position()
            state =
                when (val current = state) {
                    State.Type -> {
                        val type = integer(buffer) ?: break
                        if (chunk.out != null) arrange(chunk, type, partStart)
                        State.Length(type)
                    }
                    is State.Length -> {
                        val size = integer(buffer) ?: break
                        val bytes =
                            if (current.type in controlTypes) {
                                require(size <= 64 * 1024) { "SABR control exceeds size limit" }
                                ByteArray(size.toInt())
                            } else null
                        // Zero-length parts complete even when the header consumed the last byte.
                        consume(State.Payload(current.type, size, bytes), buffer)
                    }
                    is State.Payload -> consume(current, buffer)
                }
            if (state == State.Type && order == Order.SEEKING) {
                chunk.sink(buffer.position())
                chunk.emit(seek)
                chunk.emit(held)
                order = Order.PASSING
            }
        }
        val out = chunk.out ?: return null
        chunk.sink(buffer.limit())
        if (!chunk.changed) return null
        val bytes = out.toByteArray()
        val result = if (original.isDirect) ByteBuffer.allocateDirect(bytes.size) else ByteBuffer.allocate(bytes.size)
        result.order(original.order()).put(bytes).flip()
        return result
    }

    private fun arrange(chunk: Chunk, type: Long, partStart: Int) {
        when {
            order == Order.WAITING && type == MEDIA_HEADER -> {
                chunk.sink(partStart)
                order = Order.HOLDING
            }
            order == Order.HOLDING && type == SABR_SEEK -> {
                chunk.sink(partStart)
                order = Order.SEEKING
            }
            order == Order.HOLDING && (type == MEDIA_HEADER || type == MEDIA_END) -> {
                chunk.sink(partStart)
                chunk.emit(held)
                order = Order.PASSING
            }
        }
    }

    // Each byte of a chunk goes to the output, the held segment or the held seek, in order.
    private inner class Chunk(val buffer: ByteBuffer, val out: ByteArrayOutputStream?) {
        private var mark = buffer.position()
        var changed = false
            private set

        fun sink(to: Int) {
            val target =
                when (order) {
                    Order.HOLDING -> held
                    Order.SEEKING -> seek
                    else -> checkNotNull(out)
                }
            if (target !== out && to > mark) changed = true
            val part = buffer.duplicate()
            part.position(mark)
            target.write(ByteArray(to - mark).also { part.get(it) })
            mark = to
        }

        fun emit(stream: ByteArrayOutputStream) {
            if (stream.size() > 0) changed = true
            stream.writeTo(checkNotNull(out))
            stream.reset()
        }
    }

    private fun consume(payload: State.Payload, buffer: ByteBuffer): State {
        val count = minOf(payload.remaining, buffer.remaining().toLong()).toInt()
        payload.bytes?.let { buffer.get(it, it.size - payload.remaining.toInt(), count) }
            ?: buffer.position(buffer.position() + count)
        payload.remaining -= count
        if (payload.remaining != 0L) return payload
        payload.bytes?.let { controls(payload.type.toInt(), it) }
        return State.Type
    }

    // UMP uses prefix-coded unsigned integers rather than protobuf continuation bits.
    private fun integer(buffer: ByteBuffer): Long? {
        if (headerSize == 0 && buffer.hasRemaining()) header[headerSize++] = buffer.get()
        if (headerSize == 0) return null
        val first = header[0].toInt() and 0xFF
        val length =
            when {
                first < 128 -> 1
                first < 192 -> 2
                first < 224 -> 3
                first < 240 -> 4
                else -> 5
            }
        while (headerSize < length && buffer.hasRemaining()) header[headerSize++] = buffer.get()
        if (headerSize < length) return null
        val initial = if (length == 5) 0L else (first and ((1 shl (8 - length)) - 1)).toLong()
        val shift = if (length == 5) 0 else 8 - length
        headerSize = 0
        return (1 until length).fold(initial) { value, index ->
            value or ((header[index].toLong() and 0xFF) shl (shift + (index - 1) * 8))
        }
    }
}
