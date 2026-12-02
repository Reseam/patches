// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.chat.bindings.HiddenChats
import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val hideChats = patch(MessengerPatchStrings.hideChats) {
    description(MessengerPatchStrings.hideChatsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, chatMenu, chatListFilter)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.hideChats, ChatsSettings.manageHiddenChats))

    execute { onAction(ChatsSettings.manageHiddenChats) { HiddenChats.manage(activity) } }
}
