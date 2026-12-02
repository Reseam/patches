// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.Type
import app.reseam.patch.bind
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val NEW_MESSAGE_NOTIFICATION = "com.facebook.messaging.notify.type.NewMessageNotification"
private const val PARTICIPANT = "com.facebook.messaging.model.messages.ParticipantInfo"
private const val SECRET_STRING = "com.facebook.secure.secrettypes.SecretString"

/** Built for every incoming message, end-to-end encrypted ones too, from decrypted data. */
val notificationCreated = klass(NEW_MESSAGE_NOTIFICATION).method("<init>") { paramCount(20) }

val newMessageNotification = method("notifyNewMessage") { strings("presence_level") }

val notifiedMessage = klass(NEW_MESSAGE_NOTIFICATION).fieldOfType(MESSAGE)

// Serializes a message for the database: each column name is loaded right before its value is read.
private val messageToDb = method("messageToDb") { strings("unsent_timestamp_ms", "offline_threading_id"); hasParam(MESSAGE) }

val messageText = messageToDb
    .point { string("text") }
    .next { invokeStatic { params(MESSAGE); returns(Type.String) } }
    .callee("messageText")

private fun messageColumn(column: String, type: String) =
    messageToDb.point { string(column) }.next { field { owner(MESSAGE); type(type) } }.field("message $column")

private val messageId = messageColumn("msg_id", Type.String)
private val messageUnsentAt = messageColumn("unsent_timestamp_ms", Type.Long)

private val messageSender = method("messageSender") { inClass(klass(MESSAGE)); returns(PARTICIPANT); params() }.field("messageSender") { owner(MESSAGE) }

private val participantName = klass(PARTICIPANT).method("toString").point { string("name") }.next { field { type(SECRET_STRING) } }.field("participantName")

// The plain text; toString() gives the masked copy.
private val secretText = klass(SECRET_STRING).method("<init>") { params(Type.String) }.point { opcode(Opcode.IPUT_OBJECT) }.field("secretText")

val messageModel = bind("message") {
    fromClass(klass(MESSAGE))
    member("id") { field(messageId) }
    member("time") { field(messageColumn("timestamp_ms", Type.Long)) }
    member("thread") { field(messageColumn("thread_key", THREAD_KEY)) }
    member("sender") { field(messageSender); field(participantName); field(secretText) }
    member("senderId") { field(messageSender); field(USER_KEY); field(userKeyId) }
}

val notificationModel = bind("notification") {
    fromClass(klass(NEW_MESSAGE_NOTIFICATION))
    member("id") { field(notifiedMessage); field(messageId) }
    member("unsentAt") { field(notifiedMessage); field(messageUnsentAt) }
}
