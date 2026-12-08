// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.deezer.savetodevice

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val CHUNK = 2048
private val TRACK_SECRET = "g4el58wc0zvf9na1".toByteArray()
private val IV = IvParameterSpec(ByteArray(8) { it.toByte() })

/** Writes [file] to [output], decrypting the first full chunk of every three. */
internal fun decryptTrack(file: File, mediaId: String, output: OutputStream) {
    val key = SecretKeySpec(trackKey(mediaId), "Blowfish")
    val cipher = Cipher.getInstance("Blowfish/CBC/NoPadding")
    file.inputStream().buffered().use { input ->
        input.chunks(CHUNK).forEachIndexed { index, chunk ->
            val encrypted = index % 3 == 0 && chunk.size == CHUNK
            output.write(if (encrypted) cipher.run { init(Cipher.DECRYPT_MODE, key, IV); doFinal(chunk) } else chunk)
        }
    }
}

private fun trackKey(mediaId: String): ByteArray {
    val hash = MessageDigest.getInstance("MD5").digest(mediaId.toByteArray()).joinToString("") { "%02x".format(it) }
    return ByteArray(16) { (hash[it].code xor hash[it + 16].code xor TRACK_SECRET[it].toInt()).toByte() }
}

private fun InputStream.chunks(size: Int): Sequence<ByteArray> = generateSequence {
    val chunk = ByteArray(size)
    var filled = 0
    while (filled < size) {
        val read = read(chunk, filled, size - filled)
        if (read < 0) break
        filled += read
    }
    chunk.copyOf(filled).takeIf { filled > 0 }
}
