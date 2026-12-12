// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.history.MessageArchive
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
import app.reseam.discord.phoenix.ui.view
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject

// A chat row's body, its header and content, under the overlay that flashes the row on a jump to it.
private val ROW_BODY = view { follows(view { accessibilityId("jump-flash") }); within(MESSAGE_ROW) }

private const val MAX_MESSAGES = 1000
private const val BACKGROUND = 0x33F23F43L

// Deleted messages stay in the chat, marked in red, and come back from the archive after a restart. A delete
// confirmed in the message menu is sent from here so Phoenix keeps the message; the rest are handed back.
internal class DeletedMessages(private val archive: MessageArchive) {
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
        Rest.onResponse(ListMessages) { request, history ->
            history.body.forEach(::remember)
            restoreInto(request, history.body)
        }
        Gateway.on(MessageDelete) { delete ->
            delete.guildId?.let { guilds[delete.id] = it }
            keep(listOf(delete.id))
            false
        }
        Gateway.on(MessageDeleteBulk) {
            keep(it.ids)
            false
        }
        MessageActions.onDeleteConfirmed { message, close ->
            val channel = synchronized(seen) { seen[message] }?.getString("channel_id") ?: return@onDeleteConfirmed true
            Rest.send(DeleteMessage, channel, message).thenRun { keep(listOf(message)) }
            Views.send(close, "press")
            false
        }
        Rest.edit(DeleteMessage) { deleting[it.request.id] = it.messageId }
        Host.onEvent(Http) { http -> deleting.remove(http.id)?.takeIf { http.status in 200..299 }?.let(::restore) }
        Views.edit(ROW_BODY) { if (parent?.let(ChatRows::messageOf)?.let(::isDeleted) == true) background = BACKGROUND }
    }

    private fun remember(message: Message) = synchronized(seen) { seen[message.id] = message.json }

    private fun isDeleted(message: String) = message in deleted || archive.isKept(message)

    private fun keep(ids: Collection<String>) {
        deleted += ids
        synchronized(seen) { ids.mapNotNull(seen::get) }.forEach(archive::keep)
        Views.refresh()
    }

    // Sent after the confirmation that made Phoenix drop the message, so Phoenix takes it in again.
    private fun restore(id: String) {
        val message = synchronized(seen) { seen[id] }?.let { MessageCreate(JSONObject(it.toString())) } ?: return
        guilds.remove(id)?.let { message.guildId = it }
        keep(listOf(id))
        Gateway.dispatch(MessageCreate, message)
    }

    // Puts the kept messages back into the stretch of chat [request] asked for, newest first like Discord's.
    // A full page reaches only as far as its last message, and one short of the limit reaches the end.
    private fun restoreInto(request: ListMessages, history: MutableList<Message>) {
        val ids = history.map { it.id.toLong() }.toSet()
        val full = history.size.toLong() == request.limit
        val oldest = ids.minOrNull() ?: Long.MAX_VALUE
        val newest = ids.maxOrNull() ?: Long.MIN_VALUE
        val after = request.after?.toLong()
        val covered = when {
            request.around != null -> oldest..newest
            after != null -> (after + 1)..(if (full) newest else Long.MAX_VALUE)
            else -> (if (full) oldest else Long.MIN_VALUE)..(request.before?.toLong()?.minus(1) ?: Long.MAX_VALUE)
        }
        val missing = archive.kept(request.channelId).filter { it.getString("id").toLong().let { id -> id in covered && id !in ids } }
        if (missing.isEmpty()) return
        val merged = (history + missing.map(::Message)).sortedByDescending { it.id.toLong() }
        history.clear()
        history.addAll(merged)
    }
}
