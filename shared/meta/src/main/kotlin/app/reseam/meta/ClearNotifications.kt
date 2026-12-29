// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ClearNotifications")

package app.reseam.meta

import android.app.Activity
import android.content.Context
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.isMainThread
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.showToast
import app.reseam.meta.settings.MetaStrings
import app.reseam.runtime.Export
import com.google.common.util.concurrent.ListenableFuture

// Each removal is a request of its own, so one tap sends no more than this.
private const val LIMIT = 50

private var running = false
private var request: ListenableFuture<*>? = null

/** One app's side: [remove] starts the app's own request for a row, [drop] takes a removed row off its list. */
class NotificationList(val rows: List<Any>, val remove: (Any) -> Unit, val drop: (Any) -> Unit)

/** The app sent a request to remove a notification. The run asks for its removals on the main thread; the app removes some itself elsewhere. */
@Export
fun removalSent(answer: ListenableFuture<*>) {
    if (isMainThread()) request = answer
}

fun clearNotifications(activity: Activity, list: NotificationList) {
    if (running) return
    val rows = list.rows.take(LIMIT)
    if (rows.isEmpty()) return activity.showToast(MetaStrings.nothingToRemove)
    ReseamPatches.bundle().ui(activity).dialog()
        .title(MetaStrings.clearTitle)
        .message(MetaStrings.clearMessage(rows.size))
        .dismissAction(MetaStrings.cancel)
        .action(MetaStrings.remove) {
            if (running) return@action
            running = true
            removeNext(activity.applicationContext, list, rows, removed = 0)
        }
        .show()
}

private fun removeNext(context: Context, list: NotificationList, rows: List<Any>, removed: Int) {
    val row = rows.getOrNull(removed) ?: return finish(context, MetaStrings.removed(removed))
    request = null
    list.remove(row)
    // Offline, the apps send nothing.
    val answer = request ?: return finish(context, MetaStrings.stopped(removed))
    answer.addListener({
        if (runCatching { answer.get() }.getOrNull() == null) {
            finish(context, MetaStrings.stopped(removed))
        } else {
            list.drop(row)
            removeNext(context, list, rows, removed + 1)
        }
    }, { postToMainThread(it::run) })
}

private fun finish(context: Context, message: String) {
    running = false
    context.showToast(message)
}
