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
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.THREAD_KEY
import app.reseam.patches.messenger.core.USER_SESSION
import app.reseam.patches.messenger.core.addToolbarButton
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.messenger.core.toolbarButtons

val selectAllChats = patch(MessengerPatchStrings.selectAllChats) {
    description(MessengerPatchStrings.selectAllChatsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, chatListFilter)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.selectAllChats))

    execute {
        // Meta turns the button that starts selecting chats on per account.
        gate(ChatsSettings.selectAllChats) { selectButtonChecks.forEach { it.after { capture("allowed").assign(bool(true)) } } }
        toolbarButtons.after { SelectAll.addButton(thisObject, result.cast("java.util.AbstractCollection")) }
        toolbarTap.before { whenTrue(SelectAll.tapped(param(1))) { returnVoid() } }

        val toolbar = klass(toolbarButtons.owner)
        SelectAll.newButton.implement {
            val bar = param(0).cast(toolbarButtons.owner)
            addToolbarButton(bar.field(toolbar.fieldOfType(Type.Context)), bar.field(toolbar.fieldOfType(USER_SESSION)), param(1), param(2), param(3), param(4))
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

private val selectButton = method("selectButton") {
    strings("com.facebook.messaging.inbox.tab.plugins.core.tabtoolbarbutton.multiselectbutton.multiselecttoolbarbutton.MultiSelectButtonTabButtonImplementation")
    inClass(klass(toolbarButtons.owner))
    returns(Type.Boolean)
}

// The account's capability, the button's flag and the flag of selecting chats.
private val selectButtonChecks = listOf(
    selectButton.point { invokeVirtual { params(USER_SESSION, Type.Int); returns(Type.Boolean) } },
    selectButton.point { invokeInterface { params(Type.Long); returns(Type.Boolean) } },
    selectButton.point { invokeVirtual { params(USER_SESSION); returns(Type.Boolean) } },
).map { it.next { resultOf() }.captureAs("allowed") }

private val toolbarTap = method("toolbarTap") {
    strings("BulkArchiveThreadsButton")
    params(Type.View, Type.String, Type.String, Type.Int)
}
