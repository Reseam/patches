// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.notifications

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.xSettings
import app.reseam.x.notifications.bindings.NotificationTabs
import app.reseam.x.settings.NotificationSettings
import app.reseam.x.settings.XStrings

val customizeNotificationTabs = patch(XPatchStrings.customizeNotificationTabs) {
    description(XPatchStrings.customizeNotificationTabsDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(
            XSettingsPages.Notifications,
            XStrings.sectionNotifications,
            NotificationSettings.hideVerifiedNotificationsTab,
            NotificationSettings.hideMentionsNotificationsTab,
            NotificationSettings.hidePriorityNotificationsTab,
        ),
    )

    execute {
        NotificationTabs.tabType.implement {
            returnValue(param(0).cast(notificationTab.descriptor).field(tabType))
        }
        val tabLists = notificationTabLists.points { type("[${notificationTab.descriptor}") }
        check(tabLists.all.isNotEmpty()) { "No lists of notification tabs" }
        tabLists.forEach {
            next { invokeStatic { params("[${Type.Object}") } }
                .captureArgumentAs("tabs", 0)
                .before { capture("tabs").assign(NotificationTabs.visible(capture("tabs"))) }
        }
    }
}

private val notificationTab = klass("notificationTab") { strings("Tab(notificationTabType=") }
private val tabType = notificationTab.labelledField("notificationTabType")
private val verifiedTab = klass("verifiedNotificationTab") {
    strings("Verified")
    extends(tabType.type)
}

private val notificationTabLists = methods("notificationTabLists") {
    calls { owner(notificationTab.descriptor); name("<init>") }
    accesses { type(verifiedTab.descriptor) }
}
