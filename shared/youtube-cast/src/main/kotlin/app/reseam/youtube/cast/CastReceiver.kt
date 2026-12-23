// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import app.reseam.bundle.jsonObject
import app.reseam.bundle.objects
import app.reseam.youtube.cast.CastConnection.Companion.PLATFORM
import java.io.IOException
import java.net.InetAddress
import org.json.JSONArray
import org.json.JSONObject

private const val DEFAULT_MEDIA_RECEIVER = "CC1AD845"

/** Plays media on a Google Cast device with Google's Default Media Receiver, which only knows what we send it. */
internal class CastReceiver(val device: CastDevice, private val listener: ReceiverListener) : CastConnection.Listener {
    private class Load(val media: CastMedia, val position: Long, val play: Boolean, var url: String? = null, var request: Int = 0)

    private class Command(val type: String, val position: Long? = null)

    private val connection = CastConnection(device.address, this)
    private var relay: MediaRelay? = null

    private var statusRequest = 0
    private var appSession: String? = null
    private var transport: String? = null

    // Whether the app on the device runs for us, rather than for someone who cast before or after us.
    private var ours = false

    private var load: Load? = null
    private var mediaSession: Int? = null

    // Whether the device has the media open, so that it takes commands about it.
    private var ready = false
    private val waiting = mutableListOf<Command>()

    init {
        connection.start()
    }

    fun load(media: CastMedia, position: Long, play: Boolean) = connection.run {
        load = Load(media, position, play)
        mediaSession = null
        ready = false
        waiting.clear()
        sendLoad()
    }

    fun play() = command(Command("PLAY"))

    fun pause() = command(Command("PAUSE"))

    fun seek(position: Long) = command(Command("SEEK", position))

    /** [level] goes from 0 to 1. */
    fun setVolume(level: Float) = connection.run {
        connection.request(PLATFORM, CastNamespace.RECEIVER, "SET_VOLUME", "volume" to jsonObject("level" to level.toDouble()))
    }

    fun close() = connection.run {
        if (ours && appSession != null) connection.request(PLATFORM, CastNamespace.RECEIVER, "STOP", "sessionId" to appSession)
        relay?.close()
        connection.close()
    }

    override fun onConnected(localAddress: InetAddress) {
        relay = MediaRelay(localAddress)
        connection.connectTo(PLATFORM)
        statusRequest = connection.request(PLATFORM, CastNamespace.RECEIVER, "GET_STATUS")
    }

    // The device tells its position only when something changes, so ask for it.
    override fun onHeartbeat() {
        if (ready) connection.request(checkNotNull(transport), CastNamespace.MEDIA, "GET_STATUS")
    }

    override fun onEnded() {
        relay?.close()
        listener.onClosed()
    }

    override fun onMessage(type: String, body: JSONObject) {
        when (type) {
            "CLOSE" -> throw IOException("The receiver app ended")
            "LAUNCH_ERROR" -> throw IOException("The receiver app did not start: $body")
            "RECEIVER_STATUS" -> onReceiverStatus(body.getJSONObject("status"), body.optInt("requestId"))
            "MEDIA_STATUS" -> body.getJSONArray("status").objects().forEach { onMediaStatus(MediaStatus(it)) }
            "LOAD_FAILED", "INVALID_REQUEST", "INVALID_PLAYER_STATE" ->
                load?.takeIf { it.request == body.optInt("requestId") }?.let(::fail)
            // Someone else's media came before ours had started.
            "LOAD_CANCELLED" -> if (load?.request == body.optInt("requestId")) giveUp()
        }
    }

    private fun onReceiverStatus(status: JSONObject, request: Int) {
        status.optJSONObject("volume")?.let { listener.onVolume(it.optDouble("level", 0.0).toFloat()) }
        val app = status.optJSONArray("applications")?.objects()?.firstOrNull { it.optString("appId") == DEFAULT_MEDIA_RECEIVER }
        when {
            app != null && appSession == null -> join(app)
            app != null && app.optString("sessionId") == appSession -> Unit
            request == statusRequest -> {
                ours = true
                connection.request(PLATFORM, CastNamespace.RECEIVER, "LAUNCH", "appId" to DEFAULT_MEDIA_RECEIVER)
            }
            appSession != null -> throw IOException("Another app runs on the device")
        }
    }

    private fun join(app: JSONObject) {
        appSession = app.getString("sessionId")
        transport = app.getString("transportId").also(connection::connectTo)
        sendLoad()
    }

    private fun sendLoad() {
        val load = load ?: return
        val transport = transport ?: return
        val offer = checkNotNull(relay).offer(load.media, device) ?: return fail(load)
        ours = true
        load.url = offer.url
        load.request =
            connection.request(
                transport,
                CastNamespace.MEDIA,
                "LOAD",
                "autoplay" to load.play,
                "currentTime" to load.position / 1000.0,
                "media" to mediaInformation(load.media, offer),
            )
    }

    private fun command(command: Command) = connection.run {
        waiting += command
        if (ready) sendWaiting()
    }

    private fun sendWaiting() {
        waiting.forEach {
            connection.request(
                checkNotNull(transport),
                CastNamespace.MEDIA,
                it.type,
                "mediaSessionId" to mediaSession,
                "currentTime" to it.position?.div(1000.0),
            )
        }
        waiting.clear()
    }

    private fun onMediaStatus(status: MediaStatus) {
        val load = load ?: return
        when (status.url) {
            null -> if (status.session != mediaSession) return
            load.url -> mediaSession = status.session
            else -> {
                if (mediaSession != null && !status.isIdle) giveUp()
                return
            }
        }
        ready = !status.isIdle
        if (ready) sendWaiting()
        val position = if (status.state == ReceiverState.LOADING && !ready) load.position else status.position
        listener.onStatus(ReceiverStatus(load.media.id, status.state, position, status.failed))
    }

    private fun fail(load: Load) = listener.onStatus(ReceiverStatus(load.media.id, ReceiverState.IDLE, load.position, failed = true))

    // The app now plays for someone else, so closing must not stop it.
    private fun giveUp() {
        ours = false
        load = null
        mediaSession = null
        ready = false
        listener.onStatus(ReceiverStatus(media = null, ReceiverState.IDLE, position = 0, failed = false))
    }
}

private fun mediaInformation(media: CastMedia, offer: Offer): JSONObject =
    jsonObject(
        "contentId" to offer.url,
        "contentType" to offer.mimeType,
        "streamType" to "BUFFERED",
        "duration" to media.length / 1000.0,
        "metadata" to
            jsonObject(
                "metadataType" to 0,
                "title" to media.title,
                "subtitle" to media.artist,
                "images" to media.picture?.let { JSONArray().put(jsonObject("url" to it)) },
            ),
    )
