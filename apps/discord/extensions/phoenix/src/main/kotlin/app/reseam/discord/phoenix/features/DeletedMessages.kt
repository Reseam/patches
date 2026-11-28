// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.discord.Message
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.MessageCreate
import app.reseam.discord.phoenix.gateway.MessageDelete
import app.reseam.discord.phoenix.gateway.MessageDeleteBulk
import app.reseam.discord.phoenix.gateway.MessageUpdate
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.event.Http
import app.reseam.discord.phoenix.rest.DeleteMessage
import app.reseam.discord.phoenix.rest.ListMessages
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.background
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject

// Deleted messages stay in the chat, marked in red. Phoenix drops a message when the gateway reports
// its deletion, and drops one it deleted itself as soon as Discord confirms, so that one is handed back.
internal object DeletedMessages {
    private const val MAX_MESSAGES = 1000
    private const val BACKGROUND = 0x33F23F43L

    private val seen = object : LinkedHashMap<String, JSONObject>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, JSONObject>) = size > MAX_MESSAGES
    }
    private val deleted = ConcurrentHashMap.newKeySet<String>()
    private val guilds = ConcurrentHashMap<String, String>()
    private val deleting = ConcurrentHashMap<Int, String>()

    init {
        Gateway.edit(MessageCreate, ::remember)
        Gateway.edit(MessageUpdate) { update ->
            synchronized(seen) { seen[update.id]?.let { message -> update.json.keys().forEach { message.put(it, update.json.get(it)) } } }
        }
        Rest.onResponse(ListMessages) { history -> history.body.forEach(::remember) }
        Gateway.on(MessageDelete) { delete ->
            delete.guildId?.let { guilds[delete.id] = it }
            keep(listOf(delete.id))
        }
        Gateway.on(MessageDeleteBulk) { keep(it.ids) }
        Rest.edit(DeleteMessage) { deleting[it.request.id] = it.messageId }
        Host.onEvent(Http) { http -> deleting.remove(http.id)?.takeIf { http.status in 200..299 }?.let(::restore) }
        Views.edit(MessageContent) { message -> if (message in deleted) background = BACKGROUND }
    }

    private fun remember(message: Message) = synchronized(seen) { seen[message.id] = message.json }

    private fun keep(ids: Collection<String>): Boolean {
        deleted += ids
        Views.refresh()
        return false
    }

    // Sent after the confirmation that made Phoenix drop the message, so Phoenix takes it in again.
    private fun restore(id: String) {
        val message = synchronized(seen) { seen[id] }?.let { MessageCreate(JSONObject(it.toString())) } ?: return
        guilds.remove(id)?.let { message.guildId = it }
        deleted += id
        Gateway.dispatch(MessageCreate, message)
    }
}
