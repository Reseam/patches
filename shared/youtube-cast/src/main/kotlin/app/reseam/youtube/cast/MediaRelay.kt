// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.youtube.core.debug
import java.io.BufferedReader
import java.io.Closeable
import java.io.DataInputStream
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URL
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors

private const val BACKLOG = 16
private const val FIRST_PIECE = 256L * 1024
private const val LARGEST_PIECE = 2L * 1024 * 1024
private const val GOOGLE_TIMEOUT_MILLISECONDS = 15_000
private const val HTTP_RANGE_NOT_SATISFIABLE = 416
private val byteRange = Regex("""bytes=(\d{1,18})-(\d{0,18})|bytes=-(\d{1,18})""")

internal class Offer(val url: String, val mimeType: String)

/** A web server on [address] that hands a device our media, which Google only gives to us. */
internal class MediaRelay(private val address: InetAddress) : Closeable {
    private class ServedFile(val mimeType: String, val length: Long, val read: (LongRange) -> ByteArray)

    private class Request(val method: String, val path: String, val headers: Map<String, String>)

    private val server = ServerSocket(0, BACKLOG, address)
    private val connections = ConcurrentHashMap.newKeySet<Socket>()
    private val threads = Executors.newCachedThreadPool { Thread(it, "Reseam-MediaRelay").apply { isDaemon = true } }
    @Volatile private var files = emptyMap<String, ServedFile>()

    init {
        threads.execute(::accept)
    }

    /** Offers [media] instead of the one before, or returns null when [device] plays none of its streams. */
    fun offer(media: CastMedia, device: CastDevice): Offer? {
        val streams = media.playableStreams(device)
        if (streams.isEmpty()) return null
        val folder = "/${UUID.randomUUID()}/"
        val manifest = dashManifest(streams, media.length)?.encodeToByteArray()?.let { bytes ->
            ServedFile("application/dash+xml", bytes.size.toLong()) { bytes.sliceArray(it.first.toInt()..it.last.toInt()) }
        }
        val served = streams.withIndex().associate { (index, stream) ->
            "$folder$index" to ServedFile(stream.container, stream.length) { download(stream.url, it) }
        }
        files = if (manifest == null) served else served + ("${folder}manifest.mpd" to manifest)
        val (path, file) = files.entries.last()
        return Offer(URL("http", address.hostAddress, server.localPort, path).toString(), file.mimeType)
    }

    override fun close() {
        server.close()
        connections.forEach(Socket::close)
    }

    private fun accept() {
        try {
            while (true) {
                val connection = server.accept()
                connections += connection
                threads.execute { serve(connection) }
            }
        } catch (_: SocketException) {
            connections.forEach(Socket::close)
        }
    }

    private fun serve(connection: Socket) {
        try {
            connection.use {
                val input = it.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                while (true) answer(readRequest(input) ?: break, it.getOutputStream())
            }
        } catch (error: IOException) {
            Logger.debug(error) { "A Cast device left" }
        } catch (error: ExecutionException) {
            Logger.warn(error) { "A stream for a Cast device broke off" }
        } finally {
            connections -= connection
        }
    }

    private fun readRequest(input: BufferedReader): Request? {
        val (method, path) = input.readLine()?.split(' ')?.takeIf { it.size == 3 } ?: return null
        val headers = generateSequence { input.readLine()?.takeIf(String::isNotEmpty) }
            .associate { it.substringBefore(':').lowercase() to it.substringAfter(':').trim() }
        return Request(method, path, headers)
    }

    private fun answer(request: Request, output: OutputStream) {
        fun head(status: Int, length: Long, vararg fields: String) {
            // Google asks for the page's own origin rather than a wildcard.
            val lines = listOf(
                "HTTP/1.1 $status ",
                "Content-Length: $length",
                "Accept-Ranges: bytes",
                "Access-Control-Allow-Origin: ${request.headers["origin"] ?: "*"}",
                "Access-Control-Allow-Methods: GET, HEAD, OPTIONS",
                "Access-Control-Allow-Headers: Content-Type, Accept-Encoding, Range",
                "Access-Control-Expose-Headers: Content-Length, Content-Range",
            )
            output.write((lines + fields).joinToString("\r\n", postfix = "\r\n\r\n").encodeToByteArray())
        }

        val file = files[request.path] ?: return head(HttpURLConnection.HTTP_NOT_FOUND, 0)
        if (request.method == "OPTIONS") return head(HttpURLConnection.HTTP_OK, 0)
        val asked = request.headers["range"]?.let { requestedRange(it, file.length) }
        val range = asked ?: (0 until file.length)
        if (range.isEmpty()) return head(HTTP_RANGE_NOT_SATISFIABLE, 0, "Content-Range: bytes */${file.length}")

        val pieces = pieces(range).iterator()
        var piece =
            try {
                if (request.method == "HEAD") null else file.read(pieces.next())
            } catch (error: IOException) {
                Logger.warn(error) { "A stream for a Cast device did not start" }
                return head(HttpURLConnection.HTTP_BAD_GATEWAY, 0)
            }
        head(
            if (asked == null) HttpURLConnection.HTTP_OK else HttpURLConnection.HTTP_PARTIAL,
            range.last - range.first + 1,
            "Content-Type: ${file.mimeType}",
            *listOfNotNull(asked?.let { "Content-Range: bytes ${it.first}-${it.last}/${file.length}" }).toTypedArray(),
        )
        while (piece != null) {
            val next = if (pieces.hasNext()) pieces.next().let { threads.submit(Callable { file.read(it) }) } else null
            output.write(piece)
            piece = next?.get()
        }
    }
}

private fun requestedRange(header: String, length: Long): LongRange? {
    val (first, last, fromEnd) = byteRange.matchEntire(header)?.destructured ?: return null
    return if (fromEnd.isNotEmpty()) maxOf(0, length - fromEnd.toLong()) until length
    else first.toLong()..minOf(last.toLongOrNull() ?: Long.MAX_VALUE, length - 1)
}

/**
 * Whole pieces are kept in memory, the next one while the device takes the last, so that a device that takes its time
 * never holds up Google's connection. Google slows down large requests, and small first ones make a seek quick.
 */
private fun pieces(range: LongRange): Sequence<LongRange> = sequence {
    var start = range.first
    var size = FIRST_PIECE
    while (start <= range.last) {
        val end = minOf(start + size - 1, range.last)
        yield(start..end)
        start = end + 1
        size = minOf(size * 2, LARGEST_PIECE)
    }
}

private fun download(url: String, range: LongRange): ByteArray =
    openHttp(url) {
        connectTimeout = GOOGLE_TIMEOUT_MILLISECONDS
        readTimeout = GOOGLE_TIMEOUT_MILLISECONDS
        setRequestProperty("Range", "bytes=${range.first}-${range.last}")
        if (responseCode != HttpURLConnection.HTTP_PARTIAL) throw IOException("The stream answered HTTP $responseCode")
        ByteArray((range.last - range.first + 1).toInt()).also { DataInputStream(inputStream).readFully(it) }
    }
