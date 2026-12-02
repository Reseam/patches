// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val quietIncomingCalls = patch(MessengerPatchStrings.quietIncomingCalls) {
    description(MessengerPatchStrings.quietIncomingCallsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, callAlerts)
    settings(messengerSettings, section(MessengerSettingsPages.Notifications, MessengerStrings.sectionNotifications, NotificationSettings.quietCalls))
}
