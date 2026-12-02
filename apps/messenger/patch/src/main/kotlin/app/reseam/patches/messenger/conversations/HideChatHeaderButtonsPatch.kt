// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

val hideChatHeaderButtons = patch(MessengerPatchStrings.hideChatHeaderButtons) {
    description(MessengerPatchStrings.hideChatHeaderButtonsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.hideAddFriend, ConversationSettings.hideCustomize))

    execute {
        gate(ConversationSettings.hideAddFriend) { addFriendButton.skip() }
        gate(ConversationSettings.hideCustomize) {
            pluginGates(
                "messaging.customthreads.core.customize.threadsettingsactionbutton.ThreadSettingsCustomizeChatActionButton",
            ).forEach { alwaysReturn(false) }
        }
    }
}

private val addFriendButton = method("addFriendButton") { strings("friendship_status_button") }
    .point { string("friendship_status_button") }
    .next { invokeVirtual { name("add") } }
