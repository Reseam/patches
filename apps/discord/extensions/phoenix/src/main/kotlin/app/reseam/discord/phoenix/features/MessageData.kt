// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.discord.Message
import app.reseam.discord.phoenix.ui.Views
import java.util.concurrent.ConcurrentHashMap

// What views need from their messages. Phoenix draws cached messages before their data arrives, so a
// view that asked too early is drawn again once its message comes in.
internal class MessageData<T : Any>(read: (Message) -> T) {
    private val byMessage = ConcurrentHashMap<String, T>()
    private val awaited = ConcurrentHashMap.newKeySet<String>()

    init {
        Messages.edit { message ->
            byMessage[message.id] = read(message)
            if (awaited.remove(message.id)) Views.refresh()
        }
    }

    operator fun get(message: String): T? = byMessage[message] ?: null.also { awaited += message }
}
