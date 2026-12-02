// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.chat

import app.reseam.facebook.chat.bindings.ChatBackground
import app.reseam.facebook.settings.ChatSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val chatBackground = patch(FacebookPatchStrings.chatBackground) {
    description(FacebookPatchStrings.chatBackgroundDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Chats, FacebookStrings.sectionChats, ChatSettings.chatBackground, ChatSettings.customChatBackground))

    execute {
        threadViewCreated.before { ChatBackground.apply(param(0).cast(Type.View)) }
    }
}

// The chat screen's view is ready.
private val threadViewCreated = method("threadViewCreated") { strings("MsysThreadViewFragment onViewCreated") }
