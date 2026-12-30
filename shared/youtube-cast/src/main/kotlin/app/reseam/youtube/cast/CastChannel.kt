// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import android.annotation.SuppressLint
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.string
import java.io.Closeable
import java.io.DataInputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

private const val VERSION = 1
private const val SOURCE = 2
private const val DESTINATION = 3
private const val NAMESPACE = 4
private const val PAYLOAD_TYPE = 5
private const val PAYLOAD = 6
private const val MAX_MESSAGE_BYTES = 64 * 1024
private const val CONNECT_TIMEOUT_MILLISECONDS = 10_000
private const val SILENCE_MILLISECONDS = 15_000

internal class CastMessage(val source: String, val destination: String, val namespace: String, val payload: String)

/** Cast's messages over TLS: each is a protobuf after its length. A device that stays silent, even to pings, is gone. */
internal class CastChannel(address: InetSocketAddress) : Closeable {
    private val socket = tls.socketFactory.createSocket().apply {
        soTimeout = SILENCE_MILLISECONDS
        connect(address, CONNECT_TIMEOUT_MILLISECONDS)
    }
    private val input = DataInputStream(socket.inputStream)

    val localAddress: InetAddress = socket.localAddress

    fun send(message: CastMessage) {
        val bytes =
            Proto.Writer()
                .number(VERSION, 0)
                .string(SOURCE, message.source)
                .string(DESTINATION, message.destination)
                .string(NAMESPACE, message.namespace)
                .number(PAYLOAD_TYPE, 0)
                .string(PAYLOAD, message.payload)
                .toByteArray()
        socket.outputStream.write(ByteBuffer.allocate(Int.SIZE_BYTES + bytes.size).putInt(bytes.size).put(bytes).array())
    }

    fun receive(): CastMessage {
        val size = input.readInt()
        if (size !in 0..MAX_MESSAGE_BYTES) throw IOException("A message of $size bytes")
        val fields = Proto.fields(ByteArray(size).also(input::readFully))
        return CastMessage(
            fields.string(SOURCE).orEmpty(),
            fields.string(DESTINATION).orEmpty(),
            fields.string(NAMESPACE).orEmpty(),
            fields.string(PAYLOAD).orEmpty(),
        )
    }

    override fun close() = socket.close()
}

// Devices sign their own certificates.
@SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
private object AnyCertificate : X509TrustManager {
    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit

    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}

private val tls = SSLContext.getInstance("TLS").apply { init(null, arrayOf(AnyCertificate), null) }
