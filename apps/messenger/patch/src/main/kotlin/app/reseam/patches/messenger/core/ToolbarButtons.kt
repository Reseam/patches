// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.point

/** The buttons above the chat list; the other tabs have a class of their own with the same methods. */
internal val toolbarButtons = method("toolbarButtons") {
    strings("BulkArchiveThreadsButton")
    returns(Type.List)
    params()
}

/** Adds a button in Messenger's own model to [buttons]; a tap reports [tag]. */
internal fun CodeScope.addToolbarButton(context: ValueRef, session: ValueRef, label: ValueRef, icon: ValueRef, tag: ValueRef, buttons: ValueRef) {
    val button = call(buttonBuilder, context, session)
    button.set(buttonLabel, label)
    call(buttonIcon, context, session, icon(icon), button)
    call(buttonAdd, button, tag, buttons)
}

// Every button is made by these four calls: builder, label, icon, then add to the list with its tag.
private val buttonBuilder = toolbarButtons.point { invokeStatic { params(Type.Object, Type.Object) } }.callee("buttonBuilder")

private val buttonLabel = toolbarButtons.point { invokeStatic { paramCount(3); hasParam(Type.Context); hasParam(Type.Int) } }
    .callee("buttonLabelSetter")
    .point { opcode(Opcode.IPUT_OBJECT) }
    .field("buttonLabel")

private val buttonIcon = toolbarButtons.point { invokeStatic { hasParam(USER_SESSION); paramCount(4) } }.callee("buttonIcon")

private val buttonAdd = toolbarButtons.point { invokeStatic { hasParam(Type.String); hasParam("java.util.AbstractCollection") } }.callee("buttonAdd")
