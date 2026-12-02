// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

val hideStoryTray = patch(MessengerPatchStrings.hideStoryTray) {
    description(MessengerPatchStrings.hideStoryTrayDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.hideStoryTray, ChatsSettings.hideCreateStory))

    execute {
        gate(ChatsSettings.hideStoryTray) {
            pluginGates("com.facebook.messaging.friendsinboxunit.plugins.inboxunit.FriendsInboxUnitKillSwitch").forEach { alwaysReturn(false) }
        }
        // The row adds your own tile only when it gets one, and reads it null-checked everywhere.
        gate(ChatsSettings.hideCreateStory) { storyRow.before { param(1).assign(nullObject) } }
    }
}

private val storyRow = method("storyRow") { strings("inbox_tray_unit_view_model_types_size") }
