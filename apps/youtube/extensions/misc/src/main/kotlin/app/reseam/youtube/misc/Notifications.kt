// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Notifications")

package app.reseam.youtube.misc

import android.app.Notification
import android.app.NotificationManager
import app.reseam.runtime.Export
import app.reseam.youtube.settings.AdvancedSettings

private val ungrouped
    get() = AdvancedSettings.ungroupNotifications.value

@Export
fun setGroup(builder: Notification.Builder, group: String?): Notification.Builder = if (ungrouped) builder else builder.setGroup(group)

// A group's summary stands for the notifications under it; without groups it would show as one of its own.
@Export(name = "notifyTagged")
fun notify(manager: NotificationManager, tag: String?, id: Int, notification: Notification) {
    if (!isUngroupedSummary(notification)) manager.notify(tag, id, notification)
}

@Export
fun notify(manager: NotificationManager, id: Int, notification: Notification) {
    if (!isUngroupedSummary(notification)) manager.notify(id, notification)
}

private fun isUngroupedSummary(notification: Notification) = ungrouped && notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
