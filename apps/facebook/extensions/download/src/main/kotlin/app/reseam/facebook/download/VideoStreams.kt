// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.download

import app.reseam.bundle.MediaCopy
import app.reseam.bundle.openHttp
import app.reseam.savetodevice.ByteSource
import app.reseam.savetodevice.COPY_BUFFER
import app.reseam.savetodevice.mp4Tracks
import app.reseam.savetodevice.writeMp4
import java.io.Closeable
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection

/** A file on a server, read in ranges. */
internal class RemoteFile(private val url: String) : ByteSource() {
    override val length: Long by lazy {
        openHttp(url) {
            setTimeouts()
            requestMethod = "HEAD"
            if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP $responseCode")
            contentLengthLong
        }
    }

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int =
        openHttp(url) {
            setTimeouts()
            setRequestProperty("Range", "bytes=$position-${position + size - 1}")
            if (responseCode != HttpURLConnection.HTTP_PARTIAL) throw IOException("HTTP $responseCode")
            DataInputStream(inputStream).use { it.readFully(buffer, offset, size) }
            size
        }
}

/** A stream on its way into the joined file. It is unlinked at once, so nothing of it stays however the save ends. */
private class Part(folder: File) : ByteSource(), Closeable {
    private val file = File.createTempFile("reseam", null, folder).let { path -> RandomAccessFile(path, "rw").also { path.delete() } }

    override val length get() = file.length()

    fun fill(input: InputStream) {
        val buffer = ByteArray(COPY_BUFFER)
        generateSequence { input.read(buffer).takeIf { it >= 0 } }.forEach { file.write(buffer, 0, it) }
    }

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        file.seek(position)
        return file.read(buffer, offset, size)
    }

    override fun close() = file.close()
}

/** Writes the video stream it is given as one file with [audio]. */
internal fun joinedWith(audio: DashStream?, cache: File): MediaCopy = { input, output ->
    Part(cache).use { videoPart ->
        videoPart.fill(input)
        Part(cache).use { audioPart ->
            val tracks = mp4Tracks(videoPart) + audio?.let { mp4Tracks(audioPart.apply { fill(it) }) }.orEmpty()
            writeMp4(tracks, output, tags = null, audioOnly = false) {}
        }
    }
}

private fun Part.fill(stream: DashStream) =
    openHttp(stream.url) {
        setTimeouts()
        if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP $responseCode")
        inputStream.use(::fill)
    }

private fun HttpURLConnection.setTimeouts() {
    connectTimeout = 15_000
    readTimeout = 30_000
}
