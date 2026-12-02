// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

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

val restoreOldEmojiKeyboard = patch(MessengerPatchStrings.restoreOldEmojiKeyboard) {
    description(MessengerPatchStrings.restoreOldEmojiKeyboardDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.restoreOldEmojiKeyboard))

    execute { overrideFlag(36320322219228945L, ConversationSettings.restoreOldEmojiKeyboard, false) }
}
