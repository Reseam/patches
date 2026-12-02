// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Replies")

package app.reseam.messenger.chat

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Parcelable
import app.reseam.bundle.lines
import app.reseam.messenger.settings.AutoReplySettings
import app.reseam.runtime.Export
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val REPLY_ACTION = "com.facebook.orca.notify.ACTION_DIRECT_REPLY"
private val AUTO_REPLY_PAUSE = TimeUnit.MINUTES.toMillis(5)

private val lastAutoReply = ConcurrentHashMap<String, Long>()
private val sending = Executors.newSingleThreadExecutor()

/** Sends [text] to the chat [chat] names the way a notification's Reply does. */
@Export
external fun send(context: Context, chat: Intent, text: String)

internal fun sendLater(chat: Intent, text: String) {
    sending.execute { send(app, chat, text) }
}

/**
 * The chat a notification's Reply answers, for any chat. Without a path the data names no chat, so the ThreadKey
 * extra decides, which works for groups and end-to-end encrypted chats too.
 */
internal fun chatIntent(thread: Parcelable): Intent = baseIntent().putExtra("thread_key", thread)

/** The same for a chat known by its ThreadKey text, which Messenger parses back. */
internal fun chatIntent(thread: String): Intent = baseIntent().putExtra("thread_key_string", thread)

private fun baseIntent() = Intent(REPLY_ACTION).setData(Uri.parse("fb-messenger://thread"))

/** Answers a message as its notification arrives, at most once every five minutes per chat. */
@Export
fun received(thread: Any?, text: String?) {
    if (!AutoReplySettings.autoReply.value || thread !is Parcelable || !attached) return
    val reply = AutoReplySettings.replyText.value.trim().takeIf { it.isNotEmpty() } ?: return
    if (!AutoReplySettings.replyToAny.value && !hasTrigger(text)) return
    val key = thread.toString()
    val now = System.currentTimeMillis()
    if (now - (lastAutoReply[key] ?: 0L) < AUTO_REPLY_PAUSE) return
    lastAutoReply[key] = now
    sendLater(chatIntent(thread), reply)
}

private fun hasTrigger(text: String?): Boolean {
    val lower = text?.lowercase(Locale.ROOT) ?: return false
    return AutoReplySettings.triggerWords.lines.any { it in lower }
}
