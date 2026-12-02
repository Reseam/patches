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

val hideInboxTabs = patch(MessengerPatchStrings.hideInboxTabs) {
    description(MessengerPatchStrings.hideInboxTabsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, inboxUnits)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.hideInboxTabs))

    execute { hideInboxUnit("INBOX_SUBTABS", ChatsSettings.hideInboxTabs) }
}
