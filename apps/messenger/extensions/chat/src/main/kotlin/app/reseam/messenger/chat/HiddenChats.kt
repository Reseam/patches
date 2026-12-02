// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HiddenChats")

package app.reseam.messenger.chat

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import app.reseam.bundle.ReseamPatches
import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export

private const val PREFERENCES = "reseam_hidden_chats"
private const val INBOX = "INBOX"
private val communityTypes = listOf("COMMUNITY_CHANNEL:", "COMMUNITY_ANNOUNCEMENT_CHANNEL:")

private val hidden: SharedPreferences get() = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

internal fun isHidden(key: String) = attached && hidden.contains(key)

/** Hides or shows the chat; returns whether it is hidden now. Hiding stays on this phone. */
internal fun toggle(key: String, name: String?): Boolean {
    if (!attached) return false
    val hide = !hidden.contains(key)
    hidden.edit().apply { if (hide) putString(key, name.orEmpty()) else remove(key) }.apply()
    return hide
}

/** Whether the main chat list leaves this chat out. Search still finds it. */
@Export
fun leftOut(folder: Enum<*>?, summary: Any?): Boolean {
    if (folder?.name != INBOX) return false
    val threadKey = threadKey(summary) ?: return false
    val key = threadKey.toString()
    val leftOut = ChatsSettings.hideChats.value && isHidden(key) ||
        ChatsSettings.hideCommunityChats.value && communityTypes.any(key::startsWith)
    if (!leftOut) listed(threadKey)
    return leftOut
}

@Export
fun manage(activity: Activity) {
    val ui = ReseamPatches.bundle().ui(activity)
    val chats = if (attached) hidden.all.map { (key, name) -> key to (name as? String).orEmpty() } else emptyList()
    if (chats.isEmpty()) {
        ui.dialog().title(MessengerStrings.hiddenChats).message(MessengerStrings.hiddenChatsEmpty).dismissAction(MessengerStrings.close).show()
        return
    }
    val labels = chats.map { (_, name) -> name.ifEmpty { MessengerStrings.unnamedChat } }.toTypedArray<CharSequence?>()
    ui.dialog().title(MessengerStrings.hiddenChats).choices(labels, -1) { index -> toggle(chats[index].first, null) }
        .dismissAction(MessengerStrings.close).show()
}
