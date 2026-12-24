// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.MessageCreate
import app.reseam.discord.phoenix.gateway.ThreadListSync
import app.reseam.discord.phoenix.rest.GetChannel
import app.reseam.discord.phoenix.rest.ListMessages
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.view
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletableFuture.completedFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

private const val MAX_MESSAGES = 10_000
private const val DIRECT_MESSAGES = "@me"
private val CHAT_BODY = view { accessibilityId("chat-body") }

// The chat a view is in, by the messages it shows. The navigation can show another chat selected: one opened
// from a link, a search or a profile, or a thread, has no item there.
internal object OpenChat {
    private val channels = lastUsed<String, String>(MAX_MESSAGES)
    private val servers = ConcurrentHashMap<String, CompletableFuture<String>>()
    private val following = AtomicBoolean()

    fun follow() {
        if (!following.compareAndSet(false, true)) return
        GivenMessages.follow()
        Phoenix.ungated {
            Messages.edit { place(it.id, it.channelId) }
            Gateway.edit(MessageCreate) { servers.putIfAbsent(it.channelId, completedFuture(it.guildId ?: DIRECT_MESSAGES)) }
            Gateway.edit(ThreadListSync) { sync -> sync.threads.forEach { servers.putIfAbsent(it.id, completedFuture(sync.guildId)) } }
            // Phoenix draws a chat it has saved before it asks for the messages after those.
            Rest.edit(ListMessages) { request ->
                listOfNotNull(request.before, request.after).forEach { place(it, request.channelId) }
            }
        }
    }

    /** The channel of the chat [view] is in, or null while none of the messages shown is known. */
    fun channelOf(view: View): String? {
        // A chat without messages has no list, and the chat it opened over still has one further out.
        val chat = view.ancestors.firstOrNull { it.find(MESSAGE_LIST) != null || it.find(CHAT_BODY) != null }
        val messages = chat?.find(MESSAGE_LIST) ?: return null
        // A thread opens with a message of the channel it is in.
        return messages.children.asReversed().firstNotNullOfOrNull { row ->
            ChatRows.messageOf(row)?.let { synchronized(channels) { channels[it] } }
        }
    }

    /** The server [channel] is in, as Discord's links name it, asked for when no event has said it. */
    fun serverOf(channel: String): CompletableFuture<String> = servers.computeIfAbsent(channel) {
        Rest.get(GetChannel, channel).thenApply { it.body.guildId ?: DIRECT_MESSAGES }
            .whenComplete { _, error -> if (error != null) servers.remove(channel) }
    }

    private fun place(message: String, channel: String) = synchronized(channels) { channels[message] = channel }
}
