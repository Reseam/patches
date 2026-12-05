// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.misc.bindings.Notifications
import app.reseam.youtube.settings.AdvancedSettings
import app.reseam.youtube.settings.YouTubeStrings

val ungroupNotifications = patch(YouTubePatchStrings.ungroupNotifications) {
    description(YouTubePatchStrings.ungroupNotificationsDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Advanced, YouTubeStrings.sectionNotifications, AdvancedSettings.ungroupNotifications))

    execute {
        bytecode.redirectCalls("android.app.Notification\$Builder", "setGroup", Notifications.setGroup)
        listOf(Notifications.notify, Notifications.notifyTagged).forEach { bytecode.redirectCalls("android.app.NotificationManager", "notify", it) }
    }
}
