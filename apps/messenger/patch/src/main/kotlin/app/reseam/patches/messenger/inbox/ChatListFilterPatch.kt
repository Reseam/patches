// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.chat.bindings.Chat
import app.reseam.messenger.chat.bindings.HiddenChats
import app.reseam.messenger.chat.bindings.SelectAll
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.bind
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.skipWhen
import app.reseam.patches.messenger.core.IMMUTABLE_LIST_BUILDER
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.THREAD_SUMMARY
import app.reseam.patches.messenger.core.folderEnum

private const val CHAT_SUPPLIER = "com.facebook.messaging.msys.threadlist.plugins.core.itemsupplier.ThreadListItemSupplierImplementation"

// Leaves chats out of the main chat list as it is built, and remembers what it listed for Select all. Search uses
// another list and still finds left-out chats.
val chatListFilter = patch {
    compatibleWith(MESSENGER)
    // Reads each chat's key.
    dependsOn(chatMenu)

    execute {
        appEntry { Chat.init(application) }
        val selectionHelper = klass(CHAT_SUPPLIER).fieldOfType(multiSelect.owner)
        chatItems.before { SelectAll.listing() }
        chatItems.after { SelectAll.built(thisObject.field(selectionHelper), result) }
        chatAdd.skipWhen { HiddenChats.leftOut(supplierModel.member("folder", thisObject), capture("summary")) }
    }
}

private val chatItems = method("chatItems") {
    inClass(klass(CHAT_SUPPLIER))
    strings("ThreadListItemSupplierImplementation.getInboxItems")
}

// Each chat becomes an item from its ThreadSummary, then goes into the list; the add's result is unused.
private val chatAdd = chatItems
    .point {
        invokeVirtual { params("com.facebook.common.util.TriState", "com.facebook.messaging.inbox.units.StaticUnitConfig", THREAD_SUMMARY, "com.facebook.xapp.messaging.map.HeterogeneousMap") }
    }
    .captureArgumentAs("summary", 3)
    .next { invokeVirtual { owner(IMMUTABLE_LIST_BUILDER); name("add") } }

// The supplier's multi-select helper knows which folder it lists.
internal val multiSelect = method("multiSelectBroadcast") { strings("INBOX_MULTI_SELECT_THREAD_SELECTED", "FOLDER_MULTI_SELECT_THREAD_SELECTED") }

private val supplierModel = bind("chatSupplier") {
    fromClass(klass(CHAT_SUPPLIER))
    member("folder") { field(multiSelect.owner); field(folderEnum.descriptor) }
}
