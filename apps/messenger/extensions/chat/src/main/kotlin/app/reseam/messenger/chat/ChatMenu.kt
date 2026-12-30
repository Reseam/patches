// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ChatMenu")

package app.reseam.messenger.chat

import android.content.Context
import android.widget.Toast
import app.reseam.bundle.showToast
import app.reseam.messenger.settings.ChatMenuSettings
import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export

// A row's id is what a tap reports; Messenger's own rows use ids below 0x100.
private const val HIDE_CHAT_ROW = "reseam hide chat"
private const val SCHEDULE_MESSAGE_ROW = "reseam schedule message"
private const val TRACK_PERSON_ROW = "reseam track person"
private val HIDE_CHAT = HIDE_CHAT_ROW.hashCode()
private val SCHEDULE_MESSAGE = SCHEDULE_MESSAGE_ROW.hashCode()
private val TRACK_PERSON = TRACK_PERSON_ROW.hashCode()

/** A menu row in Messenger's own model, from [icon] (its icon enum's constant name). Messenger refuses an empty [title]. */
@Export
external fun newRow(id: Int, icon: String, title: String, analyticsName: String): Any?

/** The chat's ThreadSummary held by one of the menu composites. */
@Export
external fun summaryOf(menu: Any?): Any?

@Export
external fun contextOf(menu: Any?): Context?

@Export
external fun threadKey(summary: Any?): Any?

@Export
external fun threadName(summary: Any?): String?

@Export
fun addRows(rows: ArrayList<Any?>?, menu: Any?) {
    val key = keyOf(menu) ?: return
    if (rows == null) return
    if (ChatsSettings.hideChats.value) {
        val hidden = isHidden(key)
        rows += newRow(HIDE_CHAT, if (hidden) "EYE" else "EYE_CROSS", if (hidden) MessengerStrings.showInChatList else MessengerStrings.hideFromChatList, HIDE_CHAT_ROW)
    }
    if (ChatMenuSettings.scheduledMessages.value) rows += newRow(SCHEDULE_MESSAGE, "CALENDAR", MessengerStrings.scheduleMessage, SCHEDULE_MESSAGE_ROW)
    if (ChatMenuSettings.trackContacts.value && isOneToOne(key)) {
        val tracked = isTracked(key)
        rows += newRow(TRACK_PERSON, if (tracked) "EYE_CROSS" else "EYE", if (tracked) MessengerStrings.stopTracking else MessengerStrings.trackPerson, TRACK_PERSON_ROW)
    }
}

/** Handles a tap on one of our rows; Messenger's own rows pass through. */
@Export
fun tapped(menu: Any?, id: Int): Boolean {
    if (id != HIDE_CHAT && id != SCHEDULE_MESSAGE && id != TRACK_PERSON) return false
    val key = keyOf(menu) ?: return true
    val context = contextOf(menu) ?: return true
    when (id) {
        SCHEDULE_MESSAGE -> compose(context, key, nameOf(menu).orEmpty())
        TRACK_PERSON -> {
            val tracked = toggleTracking(key, nameOf(menu))
            context.showToast(if (tracked) MessengerStrings.trackingStarted else MessengerStrings.trackingStopped, Toast.LENGTH_SHORT)
        }
        HIDE_CHAT -> {
            val hidden = toggle(key, nameOf(menu))
            context.showToast(if (hidden) MessengerStrings.chatHidden else MessengerStrings.chatShown, Toast.LENGTH_SHORT)
        }
    }
    return true
}

private fun keyOf(menu: Any?): String? = threadKey(summaryOf(menu))?.toString()

private fun nameOf(menu: Any?): String? = summaryOf(menu)?.let(::threadName)
