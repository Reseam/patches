// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.overrideFlag
import app.reseam.patches.messenger.core.serverFlags
import app.reseam.patches.messenger.core.signatureCheck

// Messenger's test moving the camera, gallery and mic into the + menu.
val chatBarButtonsInMenu = patch(MessengerPatchStrings.chatBarButtonsInMenu) {
    description(MessengerPatchStrings.chatBarButtonsInMenuDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.chatBarButtonsInMenu))

    execute { listOf(0x10104dc000740e7L, 0x10104dc000f40e8L, 0x10104dc001440ebL).forEach { overrideFlag(it, ConversationSettings.chatBarButtonsInMenu, true) } }
}
