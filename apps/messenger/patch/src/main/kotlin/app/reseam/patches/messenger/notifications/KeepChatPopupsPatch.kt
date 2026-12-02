// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.notifications.bindings.ChatPopups
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val keepChatPopups = patch(MessengerPatchStrings.keepChatPopups) {
    description(MessengerPatchStrings.keepChatPopupsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Notifications, MessengerStrings.sectionNotifications, NotificationSettings.keepChatPopups))

    execute {
        gate(NotificationSettings.keepChatPopups) {
            channelImportance.before { param(4).assign(ChatPopups.importance(param(0), param(4))) }
        }
    }
}

// Messenger lowers the Chats channel when it expects a chat head to show instead, and the channel stays lowered.
private val channelImportance = method("channelImportance") { strings("recreateChannel for updating channel importance") }
