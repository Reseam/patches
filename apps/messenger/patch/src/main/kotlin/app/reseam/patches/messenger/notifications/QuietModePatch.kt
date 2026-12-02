// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.notifications.bindings.Notifications
import app.reseam.messenger.notifications.bindings.QuietMode
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val quietMode = patch(MessengerPatchStrings.quietMode) {
    description(MessengerPatchStrings.quietModeDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, callAlerts)
    settings(
        messengerSettings,
        section(MessengerSettingsPages.Notifications, MessengerStrings.sectionNotifications, NotificationSettings.takeBreak, NotificationSettings.quietEveryNight, NotificationSettings.quietFrom, NotificationSettings.quietUntil),
    )

    execute {
        onAction(NotificationSettings.takeBreak) { QuietMode.takeBreak(activity) }
        messagePosts.forEach { before { param(0).assign(QuietMode.notification(param(0))) } }
    }
}

// Both end in NotificationManagerCompat.notify for message notifications.
private val messagePosts = methods("messagePosts") {
    inClass(klass("notificationDispatcher") { strings("NotificationDispatcher") })
    param(0, "android.app.Notification")
    returns(Type.Boolean)
}
