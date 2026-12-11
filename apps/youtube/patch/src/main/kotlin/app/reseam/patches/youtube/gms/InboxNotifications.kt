// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.gms

import app.reseam.patch.PatchRuntime
import app.reseam.patch.appEntry
import app.reseam.patch.className
import app.reseam.youtube.notifications.bindings.InboxJob
import app.reseam.youtube.notifications.bindings.InboxNotifications

private const val NOTIFICATION_ICON = "ic_stat_yt_notification_logo"

internal fun PatchRuntime.notifyFromInbox() {
    val icon = resources.id("drawable", NOTIFICATION_ICON)?.toInt() ?: error("drawable/$NOTIFICATION_ICON missing")
    InboxNotifications.smallIcon.implement { returnValue(int(icon)) }
    appEntry { InboxNotifications.schedule(application) }
    manifest.edit {
        val job = createElement("service").apply {
            this["android:name"] = className(InboxJob.descriptor)
            this["android:permission"] = "android.permission.BIND_JOB_SERVICE"
            this["android:exported"] = "false"
        }
        findByTag("application").first().appendChild(job)
    }
}
