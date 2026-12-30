// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NotificationsTab")

package app.reseam.messenger.notifications

import android.view.View
import app.reseam.bundle.findActivity
import app.reseam.meta.NotificationList
import app.reseam.meta.clearNotifications
import app.reseam.meta.settings.MetaStrings
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private const val MARK_ALL_TAG = "ReseamMarkAllAsReadButton"
private const val CLEAR_ALL_TAG = "ReseamClearAllButton"

private val providers = ConcurrentHashMap<Any, Any>()

// While marking everything, the ids Messenger would send one by one.
private var gathered: MutableList<String?>? = null

// What the next mark-as-read request carries instead of its one id.
private var batch: List<Any?>? = null

/** The tab's notifications as Messenger holds them, before it groups similar ones. */
@Export
external fun rows(provider: Any): List<Any>

/** Swaps the tab's list for [changed] if it is still [current]. */
@Export
external fun replaceRows(provider: Any, current: List<Any>, changed: List<Any>): Boolean

@Export
external fun idOf(row: Any): String?

@Export
external fun sourceOf(row: Any): Enum<*>?

/** Messenger's own Mark as read of one row. */
@Export
external fun markRead(provider: Any, row: Any)

@Export
external fun sendRead(provider: Any, id: String?)

/** Messenger's own request to remove one row; it leaves the list alone. */
@Export
external fun remove(provider: Any, row: Any)

@Export
fun created(session: Any, provider: Any) {
    providers[session] = provider
}

@Export
fun markAllLabel(): String = MetaStrings.markAllAsRead

@Export
fun clearAllLabel(): String = MetaStrings.clearAll

@Export
fun markAllTag(): String = MARK_ALL_TAG

@Export
fun clearAllTag(): String = CLEAR_ALL_TAG

@Export
fun tapped(view: View?, tag: String?, session: Any): Boolean {
    if (tag != MARK_ALL_TAG && tag != CLEAR_ALL_TAG) return false
    val provider = providers[session] ?: return true
    if (tag == MARK_ALL_TAG) markAll(provider) else view?.context?.findActivity()?.let { clearNotifications(it, removable(provider)) }
    return true
}

/** Whether [id] waits for the one request that marks everything. */
@Export
fun gathers(id: String?): Boolean = gathered?.add(id) == true

/** The ids a mark-as-read request carries. */
@Export
fun idsToMark(id: Any?): List<Any?> = batch ?: listOf(id)

private fun markAll(provider: Any) {
    val ids = mutableListOf<String?>()
    gathered = ids
    try {
        rows(provider).forEach { markRead(provider, it) }
    } finally {
        gathered = null
    }
    if (ids.isEmpty()) return
    batch = ids
    try {
        sendRead(provider, ids.first())
    } finally {
        batch = null
    }
}

// Security alerts and rows made on this phone are removed in other ways, without an answer from the server.
private fun removable(provider: Any) = NotificationList(
    rows(provider).filter { sourceOf(it)?.name == "SERVER" },
    remove = { remove(provider, it) },
    drop = { row -> drop(provider, idOf(row)) },
)

private tailrec fun drop(provider: Any, id: String?) {
    val current = rows(provider)
    if (!replaceRows(provider, current, current.filter { idOf(it) != id })) drop(provider, id)
}
