// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.translate

import app.reseam.bundle.readAtomically
import app.reseam.bundle.writeAtomically
import java.io.File
import java.util.concurrent.ConcurrentHashMap

// The ids of the chats you translate, one per line.
internal class TranslatedChats(private val file: File) {
    private val ids = ConcurrentHashMap.newKeySet<String>().apply { addAll(file.readAtomically().lines().filter(String::isNotEmpty)) }

    operator fun contains(channel: String) = channel in ids

    /** Whether the chat is translated now. */
    @Synchronized
    fun toggle(channel: String): Boolean {
        val translated = !ids.remove(channel)
        if (translated) ids += channel
        file.writeAtomically(ids.joinToString("\n"))
        return translated
    }
}
