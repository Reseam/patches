// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.Chat
import app.reseam.messenger.chat.bindings.Replies
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.USER_SESSION

private const val REPLY_TAG = "direct_reply_intent"

// Sends a text the way a notification's Reply does, inside the app's own process, so nothing has to start Messenger's
// reply service from the background.
val replySender = patch {
    compatibleWith(MESSENGER)

    execute {
        appEntry { Chat.init(application) }
        Replies.send.implement {
            val sender = newInstance(replySend.parameterTypes[2], proto(Type.Void, Type.Context), param(0))
            call(replySend, param(1), call(currentSession), sender, param(2), string(REPLY_TAG), bool(true))
            returnVoid()
        }
    }
}

private val replyHandler = method("directReply") {
    inClass(klass("com.facebook.messaging.notify.service.MessengerDirectReplyService"))
    strings(REPLY_TAG)
}

private val replySend = replyHandler.point { string(REPLY_TAG) }
    .next { invokeStatic { returns("com.google.common.util.concurrent.ListenableFuture") } }
    .callee("replySend")

private val currentSession = replyHandler.point { invokeStatic { params(); returns(USER_SESSION) } }.callee("currentSession")
