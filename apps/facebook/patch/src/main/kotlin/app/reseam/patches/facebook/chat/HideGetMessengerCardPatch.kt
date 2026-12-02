// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.chat

import app.reseam.facebook.settings.ChatSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patch.klass

// A re-signed Facebook can't see that Messenger is installed, so the card stays.
val hideGetMessengerCard = patch(FacebookPatchStrings.hideGetMessengerCard) {
    description(FacebookPatchStrings.hideGetMessengerCardDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Chats, FacebookStrings.sectionChats, ChatSettings.hideGetMessenger))

    execute {
        gate(ChatSettings.hideGetMessenger) {
            getMessengerCard.alwaysReturnNull()
        }
    }
}

private val dismissibleInboxHeader = klass("dismissibleInboxHeader") { strings("DismissibleInboxNativeHeader") }

private val getMessengerCard = method("getMessengerCard") { calls { owner(dismissibleInboxHeader.descriptor); name("<init>") } }

