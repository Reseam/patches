// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ReelSends")

package app.reseam.instagram.pinned

import android.os.SystemClock
import android.view.ViewConfiguration
import app.reseam.runtime.Export

@Export external fun retry(queue: Any?, message: String)

internal data class ReelSend(val reel: String, val person: String)

private class Message(val queue: Any?, val id: String) {
    var changes = 0
}

internal enum class SendState { SENDING, SENT, FAILED }

private val states = HashMap<ReelSend, SendState>()
private val tappedAt = HashMap<ReelSend, Long>()
private val messages = HashMap<ReelSend, Message>()
private val queueing = ThreadLocal<ReelSend>()

internal lateinit var onStateChanged: (ReelSend, SendState) -> Unit

internal fun stateOf(send: ReelSend): SendState? = synchronized(states) { states[send] }

internal fun deliver(send: ReelSend, queue: () -> Unit) {
    val now = SystemClock.uptimeMillis()
    val doubleTap = tappedAt.put(send, now)?.let { now - it < ViewConfiguration.getDoubleTapTimeout() } == true
    if (doubleTap || stateOf(send) == SendState.SENDING) return
    if (retried(send)) return
    update(send, SendState.SENDING)
    queueing.set(send)
    queue()
    if (queueing.get() != null) {
        queueing.remove()
        update(send, SendState.FAILED)
    }
}

/** Whether Instagram took a failed message again. It no longer has one the user deleted in the chat. */
private fun retried(send: ReelSend): Boolean {
    val failed = synchronized(states) { messages[send] } ?: return false
    val before = failed.changes
    // A message the queue takes back changes its state before this returns. One it does not is out of the queue.
    retry(failed.queue, failed.id)
    if (failed.changes != before) return true
    synchronized(states) { messages.remove(send) }
    return false
}

/** Instagram queues a message while [deliver] runs, on the same thread. */
@Export
fun queued(queue: Any?, message: String) {
    val send = queueing.get() ?: return
    queueing.remove()
    synchronized(states) { messages[send] = Message(queue, message) }
}

@Export
fun changed(message: String, state: String) {
    val send = synchronized(states) {
        val (send, changed) = messages.entries.find { it.value.id == message } ?: return
        changed.changes++
        send
    }
    when (state) {
        "uploaded" -> finish(send, SendState.SENT)
        "upload_failed_permanent" -> finish(send, SendState.FAILED)
        "upload_failed_transient" -> update(send, SendState.FAILED)
        else -> update(send, SendState.SENDING)
    }
}

private fun finish(send: ReelSend, state: SendState) {
    synchronized(states) { messages.remove(send) }
    update(send, state)
}

private fun update(send: ReelSend, state: SendState) {
    val before = synchronized(states) { states.put(send, state) }
    if (before != state) onStateChanged(send, state)
}
