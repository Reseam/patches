// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.notifications.bindings.NotificationsTab
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val clearNotifications = patch(MessengerPatchStrings.clearNotifications) {
    description(MessengerPatchStrings.clearNotificationsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, notificationsTab)
    settings(messengerSettings, section(MessengerSettingsPages.Notifications, MessengerStrings.sectionNotifications, NotificationSettings.clearAllNotifications))

    execute { addTabButton(NotificationSettings.clearAllNotifications, "TRASH", NotificationsTab.clearAllLabel, NotificationsTab.clearAllTag) }
}
