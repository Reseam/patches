// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NotificationTabs")

package app.reseam.x.notifications

import app.reseam.runtime.Export
import app.reseam.x.settings.NotificationSettings

private val hideToggles =
    mapOf(
        "Verified" to NotificationSettings.hideVerifiedNotificationsTab,
        "Mentions" to NotificationSettings.hideMentionsNotificationsTab,
        "Priority" to NotificationSettings.hidePriorityNotificationsTab,
    )

@Export external fun tabType(tab: Any): Any

@Export
fun visible(tabs: Array<Any>): Array<Any> =
    tabs.filterNot { hideToggles[tabType(it).toString()]?.value == true }.toTypedArray()
