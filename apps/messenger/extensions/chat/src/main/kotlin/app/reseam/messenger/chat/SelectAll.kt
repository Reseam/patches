// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SelectAll")

package app.reseam.messenger.chat

import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import java.util.AbstractCollection

private const val SELECT_ALL_TAG = "ReseamSelectAllButton"

// The main chat list as last built: its chats' ThreadKeys, its items and its multi-select helper.
private var building = mutableListOf<Any>()
private var listedKeys: List<Any> = emptyList()
private var listedItems: Any? = null
private var selection: Any? = null

/** A toolbar button in Messenger's own model, added to [buttons]. */
@Export
external fun newButton(toolbar: Any?, label: String, icon: String, tag: String, buttons: AbstractCollection<Any?>)

@Export
external fun isSelecting(selection: Any?): Boolean

@Export
external fun selected(selection: Any?): Set<Any?>?

/** Adds or removes the chat from the selection, as a tap on its row does. */
@Export
external fun toggle(selection: Any?, key: Any?)

@Export
external fun refresh(selection: Any?, items: Any?)

@Export
fun listing() {
    building = mutableListOf()
}

internal fun listed(key: Any?) {
    if (key != null) building += key
}

@Export
fun built(helper: Any?, items: Any?) {
    listedKeys = building
    listedItems = items
    selection = helper
}

@Export
fun addButton(toolbar: Any?, buttons: AbstractCollection<Any?>?) {
    if (buttons == null || !ChatsSettings.selectAllChats.value || !isSelecting(selection)) return
    val all = allSelected()
    newButton(toolbar, if (all) MessengerStrings.unselectAll else MessengerStrings.selectAll, if (all) "CHECKMARK_CIRCLE" else "CHECKMARK_CIRCLE_OUTLINE", SELECT_ALL_TAG, buttons)
}

/** Selects every chat the list has loaded, or clears them when all are selected already. */
@Export
fun tapped(tag: String?): Boolean {
    if (tag != SELECT_ALL_TAG) return false
    val current = selected(selection).orEmpty()
    val select = !allSelected()
    listedKeys.filter { (it in current) != select }.forEach { toggle(selection, it) }
    refresh(selection, listedItems)
    return true
}

private fun allSelected(): Boolean {
    val current = selected(selection).orEmpty()
    return listedKeys.isNotEmpty() && listedKeys.all { it in current }
}
