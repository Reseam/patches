// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.chat

import app.reseam.facebook.settings.ChatSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.activeNow
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.returnEmptySection
import app.reseam.patches.facebook.core.signatureCheck

val hideChatListClutter = patch(FacebookPatchStrings.hideChatListClutter) {
    description(FacebookPatchStrings.hideChatListClutterDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Chats, FacebookStrings.sectionChats, ChatSettings.hideActiveNow, ChatSettings.hideBanners))

    execute {
        gate(ChatSettings.hideActiveNow) {
            activeNow.before { returnEmptySection(activeNow) }
        }
        gate(ChatSettings.hideBanners) {
            topBanner.alwaysReturnNull()
        }
    }
}

// Banners at the top of the chat list, such as the one asking to turn on notifications.
private val topBanner = method("topBanner") { strings("progressivediodeview") }
