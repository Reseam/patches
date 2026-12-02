// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val hideCallGames = patch(MessengerPatchStrings.hideCallGames) {
    description(MessengerPatchStrings.hideCallGamesDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.hideCallGames))

    execute { gate(ConversationSettings.hideCallGames) { callGames.alwaysReturn(false) } }
}

private val callGames = method("callGames") {
    returns(Type.Boolean)
    literals(0x71L)
    accesses { owner("com.facebook.rsys.call.gen.CallModel"); name("CONVERTER") }
}
