// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.savetodevice

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

/** The metadata written into a saved audio file. [track] is a (number, total) pair. */
class Tags(
    val title: String,
    val artist: String?,
    val album: String?,
    val track: Pair<Int, Int>?,
    val cover: Cover?,
)

class Cover(val bytes: ByteArray, val png: Boolean)

/** Cover art as the JPEG or PNG that tag formats carry, re-encoding anything else to JPEG. */
fun coverOf(bytes: ByteArray?): Cover? {
    if (bytes == null) return null
    return when {
        bytes.startsWith(0xFF, 0xD8) -> Cover(bytes, png = false)
        bytes.startsWith(0x89, 0x50, 0x4E, 0x47) -> Cover(bytes, png = true)
        else -> {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val jpeg = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            bitmap.recycle()
            Cover(jpeg.toByteArray(), png = false)
        }
    }
}

private fun ByteArray.startsWith(vararg prefix: Int): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it].toByte() }
