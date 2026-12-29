// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NotificationsTab")

package app.reseam.facebook.notifications

import android.content.Context
import android.view.View
import app.reseam.bundle.findActivity
import app.reseam.facebook.settings.NotificationSettings
import app.reseam.meta.NotificationList
import app.reseam.meta.clearNotifications
import app.reseam.meta.settings.MetaStrings
import app.reseam.runtime.Export
import com.google.common.base.Predicate
import com.google.common.collect.ImmutableList

private const val HIDE = "HIDE"

/** A toolbar button in Facebook's own model, from [icon] (its icon enum's constant name). */
@Export
external fun newButton(label: String, icon: String, tag: String, listener: View.OnClickListener): Any?

@Export
external fun markAll(session: Any, context: Context)

/** The account's notifications, or null for the list Facebook can't take single rows out of. */
@Export
external fun listOf(session: Any): Any?

@Export
external fun rows(list: Any): List<Any?>?

@Export
external fun idOf(row: Any): String?

/** The sets of options in a row's menu. */
@Export
external fun optionSets(row: Any): List<Any?>?

@Export
external fun options(set: Any): List<Any?>?

/** What an option does on the phone, such as HIDE for Remove this notification. */
@Export
external fun actionOf(option: Any): String?

@Export
external fun serverActionOf(option: Any): String?

/** Facebook's own request for an option of a row; it leaves the list alone. */
@Export
external fun send(session: Any, context: Context, row: Any, serverAction: String)

@Export
external fun drop(list: Any, rows: Predicate<Any?>)

/** The tab's buttons with ours after them, or null when there is nothing to add. */
@Export
fun withButtons(buttons: ImmutableList<Any?>?, context: Context, session: Any, hasMarkAll: Boolean): ImmutableList<Any?>? {
    val added = listOfNotNull(markAllButton(context, session).takeUnless { hasMarkAll }, clearAllButton(session))
    return if (added.isEmpty()) null else ImmutableList.copyOf(buttons.orEmpty() + added)
}

private fun markAllButton(context: Context, session: Any): Any? {
    if (!NotificationSettings.markAllAsRead.value) return null
    return newButton(MetaStrings.markAllAsRead, "ENVELOPE_OPEN", "reseam-mark-all-as-read") { markAll(session, context) }
}

private fun clearAllButton(session: Any): Any? {
    if (!NotificationSettings.clearAllNotifications.value || listOf(session) == null) return null
    return newButton(MetaStrings.clearAll, "TRASH", "reseam-clear-all") { clearAll(it.context, session) }
}

private fun clearAll(context: Context, session: Any) {
    val activity = context.findActivity() ?: return
    val list = listOf(session) ?: return
    val removals = rows(list).orEmpty().filterNotNull().mapNotNull { row -> removalOf(row)?.let { row to it } }.toMap()
    clearNotifications(
        activity,
        NotificationList(
            removals.keys.toList(),
            remove = { send(session, activity.applicationContext, it, removals.getValue(it)) },
            drop = { row -> drop(list) { it != null && idOf(it) == idOf(row) } },
        ),
    )
}

/** What the server is told to remove [row], or null for rows without Remove this notification. */
private fun removalOf(row: Any): String? = optionSets(row).orEmpty().asSequence().filterNotNull()
    .flatMap { options(it).orEmpty() }.filterNotNull()
    .firstOrNull { actionOf(it) == HIDE }?.let(::serverActionOf)
