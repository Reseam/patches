// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.discord.Message
import app.reseam.discord.phoenix.ui.Views
import java.util.concurrent.ConcurrentHashMap

private const val MAX_MESSAGES = 1000

// What views need from their messages. Phoenix draws cached messages before their data arrives, so a
// view that asked too early is drawn again once its message comes in.
internal class MessageData<T : Any>(read: (Message) -> T) {
    // Access order keeps the messages on screen, since every draw reads them.
    private val byMessage = object : LinkedHashMap<String, T>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, T>) = size > MAX_MESSAGES
    }
    private val awaited = ConcurrentHashMap.newKeySet<String>()

    init {
        Messages.edit { message ->
            synchronized(byMessage) { byMessage[message.id] = read(message) }
            if (awaited.remove(message.id)) Views.refresh()
        }
    }

    operator fun get(message: String): T? = synchronized(byMessage) { byMessage[message] } ?: null.also { awaited += message }
}
