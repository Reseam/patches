// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Strangers")

package app.reseam.messenger.chat

import android.widget.Toast
import app.reseam.bundle.showToast
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import java.util.concurrent.TimeUnit

private const val FRIENDS = 1
private val SECOND_TAP = TimeUnit.SECONDS.toMillis(5)
private val oneToOneTypes = listOf("ONE_TO_ONE:", "ADVANCED_CRYPTO_ONE_TO_ONE:")

private var heldThread: String? = null
private var heldAt = 0L

@Export
external fun chatOf(compose: Any?): Any?

@Export
external fun threadOf(chat: Any?): Any?

@Export
external fun relationshipOf(chat: Any?): Int?

@Export
external fun otherIdOf(chat: Any?): String?

@Export
external fun messagesOf(chat: Any?): List<Any?>?

@Export
external fun senderIdOf(message: Any?): String?

/**
 * Holds the first Send to someone who isn't your friend and never wrote to you; a second tap within five seconds sends.
 * The words stay in the box, since the send hasn't read them yet.
 */
@Export
fun holdsSend(compose: Any?): Boolean {
    if (!ConversationSettings.confirmStrangers.value) return false
    val chat = chatOf(compose) ?: return false
    val thread = threadOf(chat)?.toString() ?: return false
    if (oneToOneTypes.none(thread::startsWith) || relationshipOf(chat) == FRIENDS) return false
    val other = otherIdOf(chat)
    if (other != null && messagesOf(chat).orEmpty().any { senderIdOf(it) == other }) return false
    val now = System.currentTimeMillis()
    if (heldThread == thread && now - heldAt < SECOND_TAP) {
        heldThread = null
        return false
    }
    heldThread = thread
    heldAt = now
    if (attached) app.showToast(MessengerStrings.strangerHeld, Toast.LENGTH_SHORT)
    return true
}
