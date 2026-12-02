// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LocalRead")

package app.reseam.messenger.privacy

import android.content.Context
import android.content.SharedPreferences
import app.reseam.messenger.settings.GhostSettings
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private const val PREFERENCES = "reseam_local_read"

private val readAt: SharedPreferences get() = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

// Chats Messenger counts unread that were read on this phone, as the chat list last showed them.
private val readHereOnly = ConcurrentHashMap.newKeySet<String>()

/**
 * Messenger's [unread] answer for a chat, read when it was read on this phone after its newest message; a newer
 * message brings the unread look back.
 */
@Export
fun unread(thread: Any?, newestMessage: Long, unread: Boolean): Boolean {
    val key = thread?.toString() ?: return unread
    val hidden = unread && attached && readAt.getLong(key, Long.MIN_VALUE) >= newestMessage
    if (hidden) readHereOnly.add(key) else readHereOnly.remove(key)
    return unread && !hidden
}

/** Messenger's unread total for the badge, without the chats read on this phone. */
@Export
fun badgeTotal(total: Int): Int = (total - readHereOnly.size).coerceAtLeast(0)

@Export
fun opened(thread: Any?) {
    if (GhostSettings.hideReadReceipts.value && GhostSettings.markReadOnThisPhone.value) mark(thread)
}

/** Marks the chat read on this phone only, instead of telling the sender. */
@Export
fun markedRead(thread: Any?): Boolean {
    if (!GhostSettings.keepMarkAsReadLocal.value || thread == null) return false
    mark(thread)
    return true
}

@Export
fun markedUnread(thread: Any?) {
    if (thread != null && attached) readAt.edit().remove(thread.toString()).apply()
}

private fun mark(thread: Any?) {
    if (thread != null && attached) readAt.edit().putLong(thread.toString(), System.currentTimeMillis()).apply()
}
