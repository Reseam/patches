// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val keepEmojiSearch = patch(MessengerPatchStrings.keepEmojiSearch) {
    description(MessengerPatchStrings.keepEmojiSearchDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.keepEmojiSearch))

    execute { gate(ConversationSettings.keepEmojiSearch) { stickerSearchSwitch.skip() } }
}

// Typing with the emoji tray open hands the tray Messenger's sticker search mode, right before "expression".
private val stickerSearchSwitch = method("composerTextWatcher") { strings("afterTextChanged", "expression") }
    .point { string("expression") }
    .previous { invokeInterface { params(Type.String); returns(Type.Void) } }
