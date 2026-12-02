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
import app.reseam.patches.messenger.core.overrideNumber
import app.reseam.patches.messenger.core.serverFlags
import app.reseam.patches.messenger.core.signatureCheck

// Pins past the server's own cap may not reach your other devices.
private const val PIN_LIMIT = 100L

val pinMoreChats = patch(MessengerPatchStrings.pinMoreChats) {
    description(MessengerPatchStrings.pinMoreChatsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.pinMoreChats))

    execute { overrideNumber(0x82058c00020f73L, ChatsSettings.pinMoreChats, PIN_LIMIT) }
}
