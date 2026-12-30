// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.savetodevice

import java.io.EOFException
import java.io.OutputStream

const val COPY_BUFFER = 1 shl 20

/** Random access to a stream's bytes. */
abstract class ByteSource {
    abstract val length: Long

    /** Reads up to [size] bytes at [position]; returns how many, or -1 past the end. */
    abstract fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int

    fun read(position: Long, size: Int): ByteArray = ByteArray(size).also { readFully(position, it, 0, size) }

    fun readFully(position: Long, buffer: ByteArray, offset: Int, size: Int) {
        var done = 0
        while (done < size) {
            val count = readAt(position + done, buffer, offset + done, size - done)
            if (count <= 0) throw EOFException("Read past the end of the stream")
            done += count
        }
    }

    fun copyTo(output: OutputStream, position: Long, size: Long, buffer: ByteArray) {
        var done = 0L
        while (done < size) {
            val count = minOf(buffer.size.toLong(), size - done).toInt()
            readFully(position + done, buffer, 0, count)
            output.write(buffer, 0, count)
            done += count
        }
    }
}
