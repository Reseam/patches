// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.privacy.bindings.Messages
import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.messenger.core.MESSENGER

// A chat reads each message through two layers: row cursors by index, and message items. Both get the same hooks.
val messageRows = patch {
    compatibleWith(MESSENGER)

    execute {
        methods("rowsUnsent") { name(rowUnsent.name); returns(Type.Boolean); params(Type.Int); custom { instructionCount > 0 } }
            .forEach { hookMessage(this, rowText.name, rowId.name, indexed = true) }
        methods("itemsUnsent") { name(itemUnsent.name); returns(Type.Boolean); params(); custom { instructionCount > 0 } }
            .forEach { hookMessage(this, itemText.name, itemId.name, indexed = false) }
    }
}

private fun hookMessage(unsent: MethodTarget, textName: String, idName: String, indexed: Boolean) {
    val owner = klass(unsent.owner)
    val params = if (indexed) arrayOf(Type.Int) else emptyArray()
    val text = method("text ${unsent.owner}") { inClass(owner); name(textName); params(*params) }
    val id = method("id ${unsent.owner}") { inClass(owner); name(idName); params(*params) }
    fun CodeScope.messageId() = if (indexed) thisObject.call(id, param(0)) else thisObject.call(id)
    unsent.after { whenTrue(result) { whenTrue(Messages.keepsUnsent(messageId())) { returnFalse() } } }
    text.after { returnValue(Messages.shownText(messageId(), result)) }
}

// Calls each item getter right before writing its label.
private val messageDebug = method("messageDebug") { strings("is_unsent=", "text=", "message_id=") }

private fun itemGetter(label: String, returns: String) =
    messageDebug.point { string(label) }.previous { invokeInterface { returns(returns); params() } }.callee("item $label")

private val itemUnsent = itemGetter("is_unsent=", Type.Boolean)
private val itemText = itemGetter("text=", Type.String)
private val itemId = itemGetter("message_id=", Type.String)

// The list-backed row cursor answers each index from its item, so it names the row getters.
private fun rowGetter(label: String, item: MethodTarget, returns: String) = method("row $label") {
    returns(returns)
    params(Type.Int)
    calls(item)
}

private val rowUnsent = rowGetter("unsent", itemUnsent, Type.Boolean)
private val rowText = rowGetter("text", itemText, Type.String)
private val rowId = rowGetter("id", itemId, Type.String)
