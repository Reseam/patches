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
import app.reseam.patches.messenger.core.signatureCheck

val hideRecentReels = patch(MessengerPatchStrings.hideRecentReels) {
    description(MessengerPatchStrings.hideRecentReelsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, searchSections)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.hideRecentReels))

    execute { hideSearchSection("NULL_STATE_RECENTLY_VIEWED_REELS", ChatsSettings.hideRecentReels) }
}
