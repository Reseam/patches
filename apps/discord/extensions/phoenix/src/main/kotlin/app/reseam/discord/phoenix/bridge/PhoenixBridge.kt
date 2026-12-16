// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PhoenixBridge")

package app.reseam.discord.phoenix.bridge

import android.app.Application
import android.os.Handler
import android.os.HandlerThread
import app.reseam.bundle.Logger
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.trackResumedActivity
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.Networking
import app.reseam.discord.phoenix.host.event.Ws
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.view
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import com.discord.nativeapp.leyline.bridge.WasmRuntime

@Export
fun invoke(host: Any, frame: ByteArray): ByteArray? {
    connect(host)
    if (logging) Logger.info { "phoenix call ${Host.describe(frame)}" }
    return Host.invoke(frame)
}

@Export
fun taken(frame: ByteArray): ByteArray? = Host.taken(frame)

@Export
fun reply(frame: ByteArray, reply: ByteArray?): ByteArray? = Host.reply(frame, reply)

@Export
fun deliver(host: Any, frame: ByteArray): ByteArray? {
    connect(host)
    return Host.deliver(frame)
}

@Export
fun delivered() {
    Host.delivered()
}

@Export
fun views(batch: ByteArray, length: Int): ByteArray {
    install()
    return Views.render(batch, length)
}

@Export
fun dispatch(handle: Long, frame: ByteArray): Boolean {
    if (logging) Logger.info { "phoenix dispatch ${frame.joinToString("") { "%02x".format(it) }.take(400)}" }
    Views.connect { sent -> guest!!.post { WasmRuntime.nativeDispatch(handle, sent) } }
    return Views.dispatch(frame)?.let { WasmRuntime.nativeDispatch(handle, it) } ?: true
}

@Export
fun inbound(kind: String, frame: ByteArray, inflation: Any?): ByteArray? = Gateway.inbound(kind, frame, inflation != null)

// The runtime patch fills these in.
@Export external fun names(): Array<String>

@Export external fun props(): Array<String>

@Export external fun enqueue(host: Any, frame: ByteArray)

@Export external fun call(host: Any, frame: ByteArray): ByteArray?

@Export external fun render(host: Any, batch: ByteArray, length: Int)

@Export external fun guestThread(host: Any): HandlerThread

// Discord's raw palette color resources, space-separated, which the custom themes patch fills in.
@Export external fun paletteColors(): String

lateinit var application: Application
    private set

@Export
fun start(app: Application) {
    application = app
    trackResumedActivity(app)
}

@Export
fun gate(key: String, default: Boolean) = Gate(ToggleValue(ReseamPatches.NAME, key, default))

@Volatile private var logging = false

// Phoenix takes input on its guest thread only.
@Volatile private var guest: Handler? = null

// Phoenix can start a new guest in the same process, with a new host and a new view tree.
@Volatile private var connected: Any? = null

@Export
fun log() {
    logging = true
    Host.on(Networking.Request) { request ->
        Logger.info { "phoenix request ${request.method} ${request.url}" }
        true
    }
    Host.onEvent(Ws) { ws ->
        Logger.info { "phoenix ws id=${ws.id} event=${ws.event} kind=${ws.kind} adopted=${ws.adopted} raw=${ws.rawLength} ${String(ws.payload, Charsets.UTF_8).take(80)}" }
    }
    Views.editScroll(view { }) { view, request ->
        Logger.info { "phoenix scroll ${view.id} ${view.kind} $request" }
        null
    }
    Views.edit(view { }) {
        Logger.info { "phoenix view $id $kind parent=${parent?.id} ${props.mapValues { it.value.toString().take(400) }}" }
    }
}

private fun install() {
    if (!Phoenix.installed) Phoenix.install(names(), props())
}

@Synchronized
private fun connect(host: Any) {
    install()
    if (host === connected) return
    if (connected != null) Views.reset()
    connected = host
    guest = Handler(guestThread(host).looper)
    Phoenix.connect(enqueue = { enqueue(host, it) }, call = { frame -> guest!!.post { call(host, frame) } })
    Views.connectRenderer { batch -> guest!!.post { render(host, batch, batch.size) } }
}
