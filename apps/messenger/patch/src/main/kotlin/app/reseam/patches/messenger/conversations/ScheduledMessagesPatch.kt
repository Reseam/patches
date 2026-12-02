// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.ScheduledMessages
import app.reseam.messenger.chat.bindings.ScheduledSends
import app.reseam.messenger.settings.ChatMenuSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.appEntry
import app.reseam.patch.className
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.messenger.inbox.chatMenu

val scheduledMessages = patch(MessengerPatchStrings.scheduledMessages) {
    description(MessengerPatchStrings.scheduledMessagesDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, chatMenu, replySender)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChatMenu, ChatMenuSettings.scheduledMessages, ChatMenuSettings.manageScheduledMessages))

    execute {
        appEntry { ScheduledMessages.rearm() }
        manifest.edit {
            val receiver = createElement("receiver").apply {
                this["android:name"] = className(ScheduledSends.descriptor)
                this["android:exported"] = "false"
            }
            val filter = createElement("intent-filter")
            listOf("android.intent.action.BOOT_COMPLETED", "android.intent.action.MY_PACKAGE_REPLACED").forEach { action ->
                filter.appendChild(createElement("action").apply { this["android:name"] = action })
            }
            receiver.appendChild(filter)
            findByTag("application").first().appendChild(receiver)
        }
        onAction(ChatMenuSettings.manageScheduledMessages) { ScheduledMessages.manageScheduled(activity) }
    }
}
