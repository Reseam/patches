// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.chat

import app.reseam.facebook.chat.bindings.Messenger
import app.reseam.facebook.settings.ChatSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val openChatsInMessenger = patch(FacebookPatchStrings.openChatsInMessenger) {
    description(FacebookPatchStrings.openChatsInMessengerDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Chats, FacebookStrings.sectionChats, ChatSettings.openInMessenger))

    execute {
        messengerIconTap.before { whenTrue(Messenger.open(param(0))) { returnVoid() } }
    }
}

// Taps and long presses on the Messenger icon at the top of Facebook.
private val messengerIconTap = method("messengerIconTap") {
    calls(method("messengerEligible") { strings("is_fbm_eligible") })
    paramCount(10)
}

