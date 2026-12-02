// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileMenu")

package app.reseam.messenger.chat

import android.app.Activity
import android.content.Context
import android.view.View
import app.reseam.bundle.ReseamPatches
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import com.google.common.collect.ImmutableList

private const val PREFERENCES = "reseam_profile_menu"
private const val SEEN = "seen"
private const val HIDDEN = "hidden"

@Export
external fun rowTitle(row: Any?, context: Context, message: Any?): String?

private fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

/**
 * The menu on a sender's picture without the rows picked in settings. Titles are learned as the menu shows, since the
 * rows are only known by their text.
 */
@Export
fun withoutHidden(rows: ImmutableList<Any?>?, anchor: View?, message: Any?): ImmutableList<Any?>? {
    if (rows == null || anchor == null || !ConversationSettings.hideProfileMenuItems.value) return rows
    val context = anchor.context
    val titles = rows.map { runCatching { rowTitle(it, context, message) }.getOrNull() }
    val preferences = preferences(context)
    preferences.edit().putStringSet(SEEN, preferences.getStringSet(SEEN, emptySet()).orEmpty() + titles.filterNotNull()).apply()
    val hidden = preferences.getStringSet(HIDDEN, emptySet()).orEmpty()
    return ImmutableList.copyOf(rows.filterIndexed { index, _ -> titles[index] !in hidden })
}

@Export
fun chooseProfileMenuItems(activity: Activity) {
    val preferences = preferences(activity)
    val seen = preferences.getStringSet(SEEN, emptySet()).orEmpty().sorted()
    val ui = ReseamPatches.bundle().ui(activity)
    if (seen.isEmpty()) {
        ui.dialog().title(MessengerStrings.profileMenuItems).message(MessengerStrings.profileMenuEmpty).dismissAction(MessengerStrings.close).show()
        return
    }
    val hidden = preferences.getStringSet(HIDDEN, emptySet()).orEmpty()
    val labels = seen.map { if (it in hidden) MessengerStrings.hiddenItem(it) else it }.toTypedArray<CharSequence?>()
    ui.dialog().title(MessengerStrings.profileMenuItems).choices(labels, -1) { index ->
        val title = seen[index]
        preferences.edit().putStringSet(HIDDEN, if (title in hidden) hidden - title else hidden + title).apply()
        chooseProfileMenuItems(activity)
    }.dismissAction(MessengerStrings.close).show()
}
