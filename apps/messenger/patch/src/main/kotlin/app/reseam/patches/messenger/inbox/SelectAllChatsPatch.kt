// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.chat.bindings.SelectAll
import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.THREAD_KEY
import app.reseam.patches.messenger.core.USER_SESSION
import app.reseam.patches.messenger.core.icon
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val selectAllChats = patch(MessengerPatchStrings.selectAllChats) {
    description(MessengerPatchStrings.selectAllChatsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, chatListFilter)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.selectAllChats))

    execute {
        toolbarButtons.after { SelectAll.addButton(thisObject, result.cast("java.util.AbstractCollection")) }
        toolbarTap.before { whenTrue(SelectAll.tapped(param(1))) { returnVoid() } }

        val toolbar = klass(toolbarButtons.owner)
        SelectAll.newButton.implement {
            val bar = param(0).cast(toolbarButtons.owner)
            val context = bar.field(toolbar.fieldOfType(Type.Context))
            val session = bar.field(toolbar.fieldOfType(USER_SESSION))
            val button = call(buttonBuilder, context, session)
            button.set(buttonLabel, param(1))
            call(buttonIcon, context, session, icon(param(2)), button)
            call(buttonAdd, button, param(3), param(4))
            returnVoid()
        }

        val helper = klass(multiSelect.owner)
        val store = helper.method("<init>").parameterTypes[2]
        val storeOf = { selection: ValueRef -> selection.cast(multiSelect.owner).field(helper.fieldOfType(store)) }
        SelectAll.isSelecting.implement {
            whenNull(param(0)) { returnFalse() }
            returnValue(storeOf(param(0)).field(klass(store).fieldOfType(Type.Boolean)))
        }
        SelectAll.selected.implement {
            whenNull(param(0)) { returnNull() }
            returnValue(storeOf(param(0)).call(method("selectedChats") { inClass(klass(store)); returns("com.google.common.collect.ImmutableSet"); params() }))
        }
        SelectAll.toggle.implement {
            whenNotNull(param(0)) {
                storeOf(param(0)).call(method("toggleChat") { inClass(klass(store)); params(THREAD_KEY); returns(Type.Void) }, param(1).cast(THREAD_KEY))
            }
            returnVoid()
        }
        SelectAll.refresh.implement {
            whenNotNull(param(0)) { param(0).cast(multiSelect.owner).call(multiSelect, param(1).cast(IMMUTABLE_LIST)) }
            returnVoid()
        }
    }
}

private val toolbarButtons = method("toolbarButtons") {
    strings("BulkArchiveThreadsButton")
    returns(Type.List)
    params()
}

private val toolbarTap = method("toolbarTap") {
    strings("BulkArchiveThreadsButton")
    params(Type.View, Type.String, Type.String, Type.Int)
}

// Every button is made by these four calls: builder, label, icon, then add to the list with its tag.
private val buttonBuilder = toolbarButtons.point { invokeStatic { params(Type.Object, Type.Object) } }.callee("buttonBuilder")

private val buttonLabel = toolbarButtons.point { invokeStatic { paramCount(3); hasParam(Type.Context); hasParam(Type.Int) } }
    .callee("buttonLabelSetter")
    .point { opcode(Opcode.IPUT_OBJECT) }
    .field("buttonLabel")

private val buttonIcon = toolbarButtons.point { invokeStatic { hasParam(USER_SESSION); paramCount(4) } }.callee("buttonIcon")

private val buttonAdd = toolbarButtons.point { invokeStatic { hasParam(Type.String); hasParam("java.util.AbstractCollection") } }.callee("buttonAdd")
