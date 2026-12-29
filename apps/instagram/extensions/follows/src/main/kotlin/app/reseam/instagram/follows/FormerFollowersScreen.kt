// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FormerFollowers")

package app.reseam.instagram.follows

import android.app.Activity
import android.text.format.DateUtils
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.openUrl
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.ListScreen

@Export
fun show(activity: Activity) = FormerFollowersScreen(activity).show()

private class FormerFollowersScreen(private val activity: Activity) {
    private val ui = ReseamPatches.bundle().ui(activity)
    private val screen = ui.listScreen(InstagramStrings.formerFollowers, InstagramStrings.searchPeople)

    fun show() {
        screen.show()
        FollowerHistories.storage.execute {
            val histories = FollowerHistories(activity).all()
            activity.runOnUiThread { if (histories.isEmpty()) message(InstagramStrings.formerFollowersNoList) else list(histories) }
        }
    }

    private fun list(histories: List<FollowerHistory>) {
        for (history in histories) {
            when {
                history.former.isEmpty() -> message(InstagramStrings.formerFollowersNone, history.username)
                else -> screen.group(history.username, history.former, FormerFollowerRows(activity))
            }
        }
        screen.group(null, listOf(ui.listItem(InstagramStrings.formerFollowersClear).onClick { confirmClear() }))
    }

    private fun confirmClear() {
        ui.dialog()
            .title(InstagramStrings.formerFollowersClear)
            .message(InstagramStrings.formerFollowersClearWarning)
            .dismissAction(InstagramStrings.cancel)
            .action(InstagramStrings.formerFollowersClearConfirm) { clear() }
            .show()
    }

    private fun clear() {
        FollowerHistories.storage.execute { FollowerHistories(activity).clear() }
        screen.clear()
        message(InstagramStrings.formerFollowersNoList)
    }

    private fun message(text: String, title: String? = null) {
        screen.group(title, listOf(ui.listItem(text)))
    }
}

private class FormerFollowerRows(private val activity: Activity) : ListScreen.Rows<FormerFollower> {
    override fun text(entry: FormerFollower) = entry.username

    override fun bind(entry: FormerFollower, row: ListItem) {
        row.title(entry.username)
            .supporting(DateUtils.formatDateTime(activity, entry.noticed, DateUtils.FORMAT_SHOW_DATE))
            .onClick { activity.openUrl("https://www.instagram.com/${entry.username}/") }
    }
}
