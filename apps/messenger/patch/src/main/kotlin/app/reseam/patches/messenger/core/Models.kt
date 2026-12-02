// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.bind
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.proto

/** Messenger's icon enum, shared by settings rows, menu rows and toolbar buttons; it keeps its constant names. */
val iconEnum = klass("iconEnum") { enumConstants("SETTINGS", "AI_SUMMARY", "ACTIVE_FRIENDS") }

fun CodeScope.icon(name: ValueRef): ValueRef {
    val iconClass = staticField(iconEnum.enumConstant("SETTINGS")).callVirtual("java.lang.Enum", "getDeclaringClass", proto("java.lang.Class"))
    return callStatic("java.lang.Enum", "valueOf", proto("java.lang.Enum", "java.lang.Class", Type.String), iconClass, name).cast(iconEnum.descriptor)
}

/** Chat folders: INBOX is the main chat list. */
val folderEnum = klass("folderEnum") { enumConstants("INBOX", "RESTRICTED", "BUBBLES_INBOX", "THREAD_MANAGER_INBOX") }

// Writes a chat to the database, reading each value right before its column name.
private val threadWriter = method("threadWriter") { strings("DbInsertThreadsHandler.updateThreadInVirtualFolderTableInternal") }

// The rename dialog reads the chat's own name right after loading its key; null for most one-to-one chats.
private val threadName = method("threadNameDialog") {
    inClass(klass("com.facebook.messaging.customthreads.name.dialog.ThreadNameSettingDialogFragment"))
    strings("current_thread_name")
    hasParam(THREAD_SUMMARY)
}.point { string("current_thread_name") }.next { field { owner(THREAD_SUMMARY); type(Type.String) } }.field("threadName")

/** A chat's ThreadSummary: "key" its ThreadKey, "newest" the time of its newest message, "name" its own name. */
val threadSummaryModel = bind("threadSummary") {
    fromClass(klass(THREAD_SUMMARY))
    member("key") { field(threadWriter.point { field { owner(THREAD_SUMMARY); type(THREAD_KEY) } }.field("threadKey")) }
    member("name") { field(threadName) }
    member("newest") { field(threadWriter.point { string("timestamp_ms") }.previous { field { owner(THREAD_SUMMARY); type(Type.Long) } }.field("threadNewest")) }
}

val userKeyId = klass(USER_KEY).field("id")
