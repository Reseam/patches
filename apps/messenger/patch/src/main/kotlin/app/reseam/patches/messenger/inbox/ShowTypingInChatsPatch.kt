// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.settings.ChatsSettings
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

// Read by the chat list loader, the typing store, its teardown and the row snippet; all must agree.
val showTypingInChats = patch(MessengerPatchStrings.showTypingInChats) {
    description(MessengerPatchStrings.showTypingInChatsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.showTyping))

    execute { overrideFlag(0x010100eb000013b5L, ChatsSettings.showTyping, true) }
}
