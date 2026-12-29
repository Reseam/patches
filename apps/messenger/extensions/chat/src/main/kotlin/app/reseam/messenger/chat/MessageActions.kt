// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MessageActions")

package app.reseam.messenger.chat

import android.app.Activity
import android.content.Context
import app.reseam.bundle.ReseamPatches
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import com.google.common.collect.ImmutableList
import java.util.Locale

private const val PREFERENCES = "reseam_message_actions"
private const val ORDER = "order"
private const val HIDDEN = "hidden"

/** The action a row of the menu runs, a constant of Messenger's action enum. */
@Export
external fun actionOf(row: Any?): Enum<*>

private fun preferences() = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

private fun order(): List<String> = preferences().getString(ORDER, "").orEmpty().split(',').filter { it.isNotEmpty() }

private fun hidden(): Set<String> = preferences().getStringSet(HIDDEN, emptySet()).orEmpty()

/** A message's rows in the chosen order without the hidden ones; Messenger shows the first ones and puts the rest under More. */
@Export
fun arrange(rows: ImmutableList<Any?>): ImmutableList<Any?> {
    if (!ConversationSettings.customizeMessageActions.value || !attached) return rows
    val actions = rows.associateWith { actionOf(it).name }
    val known = order()
    val learned = known + actions.values.filter { it !in known }
    if (learned.size != known.size) preferences().edit().putString(ORDER, learned.joinToString(",")).apply()
    val hidden = hidden()
    return ImmutableList.copyOf(rows.filter { actions[it] !in hidden }.sortedBy { learned.indexOf(actions[it]) })
}

@Export
fun chooseMessageActions(activity: Activity) {
    val ui = ReseamPatches.bundle().ui(activity)
    val order = if (attached) order() else emptyList()
    if (order.isEmpty()) {
        ui.dialog().title(MessengerStrings.messageActions).message(MessengerStrings.messageActionsEmpty).dismissAction(MessengerStrings.close).show()
        return
    }
    val hidden = hidden()
    val labels = order.map { if (it in hidden) MessengerStrings.hiddenItem(label(it)) else label(it) }.toTypedArray<CharSequence?>()
    ui.dialog().title(MessengerStrings.messageActions).choices(labels, -1) { index -> editAction(activity, order, index) }
        .action(MessengerStrings.resetOrder) { preferences().edit().clear().apply() }
        .dismissAction(MessengerStrings.close).show()
}

private fun editAction(activity: Activity, order: List<String>, index: Int) {
    val action = order[index]
    val hidden = hidden()
    val options = arrayOf<CharSequence?>(MessengerStrings.moveUp, MessengerStrings.moveDown, if (action in hidden) MessengerStrings.show else MessengerStrings.hide)
    ReseamPatches.bundle().ui(activity).dialog().title(label(action)).choices(options, -1) { choice ->
        val moved = order.toMutableList()
        when (choice) {
            0 -> if (index > 0) moved.add(index - 1, moved.removeAt(index))
            1 -> if (index < moved.lastIndex) moved.add(index + 1, moved.removeAt(index))
            else -> preferences().edit().putStringSet(HIDDEN, if (action in hidden) hidden - action else hidden + action).apply()
        }
        preferences().edit().putString(ORDER, moved.joinToString(",")).apply()
        chooseMessageActions(activity)
    }.dismissAction(MessengerStrings.close).show()
}

// Action names are Messenger's enum names, such as SAVE_IMAGE.
private fun label(action: String) = action.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar { it.titlecase(Locale.getDefault()) }
