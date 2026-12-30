// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** The file's text, or an empty string when it doesn't exist. */
@Throws(IOException::class)
fun File.readAtomically(): String =
    try {
        AtomicFile(this).readFully().toString(Charsets.UTF_8)
    } catch (_: FileNotFoundException) {
        ""
    }

/** Replaces the file's text, so a reader sees the old or the new text but never part of it. */
@Throws(IOException::class)
fun File.writeAtomically(text: String) = writeAtomically(text.toByteArray(Charsets.UTF_8))

/** Replaces the file's content, so a reader sees the old or the new content but never part of it. */
@Throws(IOException::class)
fun File.writeAtomically(content: ByteArray) {
    val parent = checkNotNull(parentFile) { "$this has no parent directory" }
    if (!parent.isDirectory && !parent.mkdirs()) throw IOException("Cannot create $parent")
    val atomic = AtomicFile(this)
    val output = atomic.startWrite()
    try {
        // Only IOExceptions roll back; other failures leave the pending atomic write in place.
        output.write(content)
        atomic.finishWrite(output)
    } catch (exception: IOException) {
        atomic.failWrite(output)
        throw exception
    }
}
