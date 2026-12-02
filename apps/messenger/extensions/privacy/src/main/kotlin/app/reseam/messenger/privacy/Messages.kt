// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Messages")

package app.reseam.messenger.privacy

import app.reseam.bundle.lines
import app.reseam.messenger.settings.MessageSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val REMEMBERED_TEXTS = 5000

// End-to-end encrypted text only lives in memory, so kept text lasts until Messenger restarts.
private val texts = Collections.synchronizedMap(object : LinkedHashMap<String, String>(256, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>) = size > REMEMBERED_TEXTS
})
private val unsent = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

/** Whether an unsent message stays on screen; Messenger then draws it as a normal message. */
@Export
fun keepsUnsent(id: String?): Boolean {
    if (id == null || !MessageSettings.keepDeletedMessages.value) return false
    unsent.add(id)
    return true
}

/** The text a message shows: its kept text once unsent, or hidden when it has a chosen word. */
@Export
fun shownText(id: String?, text: String?): String? {
    if (id != null && MessageSettings.keepDeletedMessages.value) {
        if (id in unsent) return MessengerStrings.unsentMessage(texts[id] ?: text.orEmpty())
        if (!text.isNullOrEmpty()) texts[id] = text
    }
    return if (hidesText(text)) MessengerStrings.hiddenMessage else text
}

@Export
fun hidesText(text: String?): Boolean {
    if (text.isNullOrEmpty() || !MessageSettings.hideMessagesByWords.value) return false
    val lower = text.lowercase(Locale.ROOT)
    return MessageSettings.hiddenWords.lines.any { it in lower }
}
