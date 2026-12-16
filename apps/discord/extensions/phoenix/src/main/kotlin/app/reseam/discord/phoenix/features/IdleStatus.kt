// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.discord.StatusType
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.WebSocket
import app.reseam.discord.phoenix.json.DiscordObject
import org.json.JSONObject

private const val PRESENCE_UPDATE = 3

private class OwnPresence(override val json: JSONObject) : DiscordObject {
    val status get() = StatusType(json.getString("status"))
    val wentIdle get() = status == StatusType.IDLE && json.getLong("since") != 0L

    fun stay(picked: StatusType) {
        json.put("status", picked.value).put("since", 0)
    }
}

// Keeps the status the user picked, which may be Idle itself, when Phoenix turns idle in the background.
internal object IdleStatus {
    @Volatile private var picked = StatusType.ONLINE

    init {
        Gateway.edit(Ready) { ready -> ready.sessions.find { it.sessionId == ready.sessionId }?.let { picked = it.status } }
        Host.edit(WebSocket.SendText) { message ->
            val frame = JSONObject(String(message.payload, Charsets.UTF_8))
            // Voice sockets number their heartbeat the same.
            val presence = frame.optJSONObject("d")?.takeIf { frame.getInt("op") == PRESENCE_UPDATE && it.has("status") }?.let(::OwnPresence) ?: return@edit
            if (presence.wentIdle) {
                presence.stay(picked)
                message.payload = frame.toString().toByteArray()
            } else {
                picked = presence.status
            }
        }
    }
}
