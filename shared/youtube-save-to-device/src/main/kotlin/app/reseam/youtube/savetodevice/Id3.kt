// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

private const val LATIN_1: Byte = 0
private const val UTF_16: Byte = 1
private const val FRONT_COVER: Byte = 3

/** An ID3v2.3 tag, the version car stereos and older players read. */
internal fun id3Tag(tags: Tags): ByteArray {
    val frames = ByteArrayOutputStream()
    // A frame: its ID, the body's size as a plain 32-bit number, two flag bytes.
    fun frame(id: String, body: ByteArray) {
        frames.write(id.toByteArray(Charsets.ISO_8859_1))
        frames.write(ByteBuffer.allocate(6).putInt(body.size).array())
        frames.write(body)
    }
    frame("TIT2", text(tags.title))
    tags.artist?.let { frame("TPE1", text(it)) }
    tags.album?.let { frame("TALB", text(it)) }
    tags.track?.let { (number, total) -> frame("TRCK", text("$number/$total")) }
    tags.cover?.let { cover ->
        val mime = if (cover.png) "image/png" else "image/jpeg"
        frame("APIC", byteArrayOf(LATIN_1) + mime.toByteArray(Charsets.ISO_8859_1) + byteArrayOf(0, FRONT_COVER, 0) + cover.bytes)
    }
    // The header gives the size of what follows it in four bytes of seven bits each.
    val size = frames.size()
    val header = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 3, 0, 0) +
        ByteArray(4) { (size shr (7 * (3 - it)) and 0x7F).toByte() }
    return header + frames.toByteArray()
}

// Latin-1 where it fits, which every player reads, otherwise UTF-16 with a byte order mark.
private fun text(value: String): ByteArray =
    if (Charsets.ISO_8859_1.newEncoder().canEncode(value)) byteArrayOf(LATIN_1) + value.toByteArray(Charsets.ISO_8859_1)
    else byteArrayOf(UTF_16) + "﻿$value".toByteArray(Charsets.UTF_16LE)
