// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import app.reseam.bundle.Logger
import app.reseam.bundle.jsonObject
import app.reseam.youtube.core.debug
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.json.JSONObject

private const val HEARTBEAT_SECONDS = 5L

internal enum class CastNamespace(val urn: String) {
    CONNECTION("urn:x-cast:com.google.cast.tp.connection"),
    HEARTBEAT("urn:x-cast:com.google.cast.tp.heartbeat"),
    RECEIVER("urn:x-cast:com.google.cast.receiver"),
    MEDIA("urn:x-cast:com.google.cast.media"),
}

/**
 * Exchanges JSON messages with a Cast device and keeps the connection alive. Its thread runs everything, [listener]
 * included, and ends with the connection; later calls do nothing.
 */
internal class CastConnection(private val address: InetSocketAddress, private val listener: Listener) {
    interface Listener {
        fun onConnected(localAddress: InetAddress)

        fun onMessage(type: String, body: JSONObject)

        /** Comes every few seconds. */
        fun onHeartbeat()

        /** The device or the network ended the connection. */
        fun onEnded()
    }

    private val worker =
        ScheduledThreadPoolExecutor(1, { Thread(it, "Reseam-Cast").apply { isDaemon = true } }, ThreadPoolExecutor.DiscardPolicy())
    private val sender = "sender-${UUID.randomUUID()}"
    private var channel: CastChannel? = null
    private var requests = 0

    fun start() = run {
        val opened = CastChannel(address).also { channel = it }
        thread(isDaemon = true, name = "Reseam-CastReader") {
            try {
                while (true) opened.receive().let { run { receive(it) } }
            } catch (error: Exception) {
                run { throw error }
            }
        }
        listener.onConnected(opened.localAddress)
        worker.scheduleWithFixedDelay({ guarded(::beat) }, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS)
    }

    fun run(action: () -> Unit) = worker.execute { guarded(action) }

    fun connectTo(destination: String) = send(destination, CastNamespace.CONNECTION, "CONNECT")

    /** Returns the number that the answer carries. */
    fun request(destination: String, namespace: CastNamespace, type: String, vararg fields: Pair<String, Any?>): Int {
        send(destination, namespace, type, "requestId" to ++requests, *fields)
        return requests
    }

    fun close() {
        channel?.close()
        worker.shutdownNow()
    }

    // The worker hides what its tasks throw, so nothing may get past this.
    private fun guarded(action: () -> Unit) {
        try {
            action()
        } catch (error: Throwable) {
            Logger.warn(error) { "The connection to a Cast device ended" }
            close()
            listener.onEnded()
        }
    }

    private fun beat() {
        send(PLATFORM, CastNamespace.HEARTBEAT, "PING")
        listener.onHeartbeat()
    }

    private fun receive(message: CastMessage) {
        val namespace = CastNamespace.entries.find { it.urn == message.namespace } ?: return
        val body = JSONObject(message.payload)
        val type = body.optString("type")
        if (type == "PING") return send(message.source, CastNamespace.HEARTBEAT, "PONG")
        if (namespace == CastNamespace.HEARTBEAT) return
        Logger.debug { "From Cast: ${message.payload}" }
        listener.onMessage(type, body)
    }

    private fun send(destination: String, namespace: CastNamespace, type: String, vararg fields: Pair<String, Any?>) {
        val payload = jsonObject("type" to type, *fields).toString()
        if (namespace != CastNamespace.HEARTBEAT) Logger.debug { "To Cast: $payload" }
        checkNotNull(channel).send(CastMessage(sender, destination, namespace.urn, payload))
    }

    companion object {
        /** The device itself, next to the apps that run on it. */
        const val PLATFORM = "receiver-0"
    }
}
