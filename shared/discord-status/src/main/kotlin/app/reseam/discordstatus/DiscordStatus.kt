// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discordstatus

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import android.os.SystemClock
import app.reseam.bundle.Logger
import app.reseam.bundle.jsonObject
import app.reseam.bundle.postToMainThread
import kotlin.math.abs

/** Reseam's application at Discord, which only shows statuses of registered ones. */
private const val APPLICATION_ID = 1587621906041802964L

private const val DISCORD = "com.discord"
private const val SERVICE = "com.discord.socialsdk.rpc.IDiscordRpcService"
private const val CONNECTION = "com.discord.socialsdk.rpc.IDiscordRpcConnection"
private const val PROTOCOL_VERSION = "1"

private const val CONNECT = IBinder.FIRST_CALL_TRANSACTION
private const val SEND = IBinder.FIRST_CALL_TRANSACTION
private const val CLOSE = IBinder.FIRST_CALL_TRANSACTION + 1
private const val CLOSED = IBinder.FIRST_CALL_TRANSACTION + 1

// Discord refuses a status with shorter or longer texts.
private const val SHORTEST_TEXT = 2
private const val LONGEST_TEXT = 128

private const val SAME_MILLISECONDS = 3_000L

// Discord drops a status after 20 minutes.
private const val REFRESH_MILLISECONDS = 15 * 60_000L

enum class DiscordActivity(internal val type: Int) {
    LISTENING(2),
    WATCHING(3),
}

/** What plays in [app], from [start] to [end] in Unix milliseconds. Without an end, as for a live stream, the time since [start] shows. */
data class DiscordStatus(
    val activity: DiscordActivity,
    val app: String,
    val title: String,
    val artist: String,
    val cover: String,
    val start: Long,
    val end: Long?,
)

private var bound = false
private var service: IBinder? = null
private var connection: IBinder? = null

/** The last status Discord got, or would have got if it was there. */
private var handled: DiscordStatus? = null
private var handledAt = 0L

/**
 * Shows [status] to everyone who sees the user's Discord profile, if Discord is there and signed in. Meant for every report
 * of a player: it sends changes, what Discord missed while it started, and a lasting status in time. Only for the main thread.
 */
fun setDiscordStatus(context: Context, status: DiscordStatus) {
    val now = SystemClock.elapsedRealtime()
    if (handled?.isStill(status) == true && now - handledAt < REFRESH_MILLISECONDS) return
    if (!bound) bound = bindDiscord(context)
    if (bound && service == null) return
    handled = status
    handledAt = now
    val open = connection ?: service?.let(::connect) ?: return
    connection = open
    open.call(CONNECTION, SEND) { writeString(request(status)) }?.recycle()
}

/** Lets go of Discord too, so that Android can end it. */
fun clearDiscordStatus(context: Context) {
    handled = null
    if (!bound) return
    connection?.call(CONNECTION, CLOSE)?.recycle()
    context.unbindService(DiscordService)
    bound = false
    service = null
    connection = null
}

/** Mods and renamed copies of Discord have package names of their own. */
private fun bindDiscord(context: Context): Boolean {
    val packages = context.packageManager.queryIntentServices(Intent(SERVICE), 0).map { it.serviceInfo.packageName }
    val discord = if (DISCORD in packages) DISCORD else packages.firstOrNull() ?: return false
    return context.bindService(Intent(SERVICE).setPackage(discord), DiscordService, Context.BIND_AUTO_CREATE)
}

private fun connect(discord: IBinder): IBinder? {
    val reply = discord.call(SERVICE, CONNECT) {
        writeLong(APPLICATION_ID)
        writeString(PROTOCOL_VERSION)
        writeStrongBinder(ConnectionCallback)
    } ?: return null
    return reply.readStrongBinder().also { reply.recycle() }
}

/** Returns null when Discord refuses or has just died. */
private fun IBinder.call(descriptor: String, code: Int, arguments: Parcel.() -> Unit = {}): Parcel? {
    val request = Parcel.obtain()
    val reply = Parcel.obtain()
    request.writeInterfaceToken(descriptor)
    request.arguments()
    return try {
        transact(code, request, reply, 0)
        reply.readException()
        reply
    } catch (e: Exception) {
        Logger.warn(e) { "Discord took no status" }
        null
    } finally {
        request.recycle()
    }
}

// The end moves when the user seeks or changes the speed.
private fun DiscordStatus.isStill(other: DiscordStatus) =
    copy(start = other.start, end = other.end) == other && abs((end ?: 0) - (other.end ?: 0)) < SAME_MILLISECONDS

private fun request(status: DiscordStatus): String =
    jsonObject(
        "cmd" to "SET_ACTIVITY",
        "nonce" to "1",
        "args" to jsonObject("pid" to Process.myPid(), "activity" to status.toJson()),
    ).toString()

private fun DiscordStatus.toJson() =
    jsonObject(
        "type" to activity.type,
        "name" to app,
        "details" to title.fitted(),
        "state" to artist.fitted(),
        "timestamps" to jsonObject("start" to start, "end" to end),
        "assets" to jsonObject("large_image" to cover),
    )

private fun String.fitted() = ifBlank { null }?.take(LONGEST_TEXT)?.padEnd(SHORTEST_TEXT)

private object DiscordService : ServiceConnection {
    // Discord is not ready for a status yet: one it gets now fails for as long as it runs.
    override fun onServiceConnected(name: ComponentName, binder: IBinder) {
        service = binder
    }

    override fun onServiceDisconnected(name: ComponentName) {
        service = null
        connection = null
        handled = null
    }
}

private object ConnectionCallback : Binder() {
    // The next status opens a new connection.
    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        if (code == CLOSED) postToMainThread { connection = null }
        return true
    }
}
