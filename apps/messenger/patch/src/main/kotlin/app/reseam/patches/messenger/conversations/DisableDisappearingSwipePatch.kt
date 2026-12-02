// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val disableDisappearingSwipe = patch(MessengerPatchStrings.disableDisappearingSwipe) {
    description(MessengerPatchStrings.disableDisappearingSwipeDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.disableDisappearingSwipe))

    execute { gate(ConversationSettings.disableDisappearingSwipe) { disappearingSwipe.alwaysReturn(false) } }
}

// The overscroll behavior's nested scroll start, which logs the swipe's impression.
private val disappearingSwipe = method("disappearingSwipe") { strings("dm_swipe_up_impression") }
