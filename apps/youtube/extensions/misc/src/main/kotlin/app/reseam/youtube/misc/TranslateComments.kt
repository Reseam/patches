// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("TranslateComments")

package app.reseam.youtube.misc

import android.net.Uri
import android.util.Base64
import app.reseam.bundle.Logger
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree

private const val COMMENT_ACTION = 65929205
private const val TRANSLATE = 22L
private const val TAP_INTERVAL_MS = 250L
private val COMMENT_TRANSLATION = listOf(9, 1, 169495254, COMMENT_ACTION, 1)

private val requested = HashSet<String>()
private val waiting = ArrayDeque<Any>()

@Export fun isCommentButton(path: StringBuilder?): Boolean = path != null && "|comment.e" in path && "|tri_state_button.e" in path

/** A comment the server sent, again when its video's comments are opened again. */
@Export
fun commentLoaded(entity: ByteArray?) {
    val action = entity?.let { ProtoTree.bytesAt(it, COMMENT_TRANSLATION) } ?: return
    synchronized(requested) { requested.remove(action.decodeToString()) }
}

/**
 * The button's command names the translation only until the comment has one, so See original stays. Each translation is
 * asked for once, until the comment is loaded again, so a failed request does not repeat.
 */
@Export
fun buttonCreated(button: Any, command: ByteArray) {
    val action = ProtoTree.messageWith(command, COMMENT_ACTION)
        ?.let { ProtoTree.bytesAt(it, listOf(COMMENT_ACTION, 1)) }?.decodeToString() ?: return
    val kind = try {
        Proto.number(Base64.decode(Uri.decode(action), Base64.URL_SAFE), 1, 0)
    } catch (_: IllegalArgumentException) {
        return
    }
    if (kind != TRANSLATE) return
    synchronized(requested) { if (!requested.add(action)) return }
    synchronized(waiting) {
        waiting.addLast(button)
        if (waiting.size == 1) mainThreadHandler().post(::tapNext)
    }
}

private fun tapNext() {
    val button = synchronized(waiting) { waiting.first() }
    try {
        tap(button)
    } catch (error: RuntimeException) {
        Logger.error(error) { "Could not translate a comment" }
    }
    synchronized(waiting) {
        waiting.removeFirst()
        if (waiting.isNotEmpty()) mainThreadHandler().postDelayed(::tapNext, TAP_INTERVAL_MS)
    }
}

/** Runs what a tap on the button runs. */
@Export external fun tap(button: Any)
