// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.USER
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

// Without the person the row has no picture; its name and Unblock come from the row's own data.
val hideBlockedPictures = patch(MessengerPatchStrings.hideBlockedPictures) {
    description(MessengerPatchStrings.hideBlockedPicturesDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.hideBlockedPictures))

    execute { gate(ConversationSettings.hideBlockedPictures) { blockedPerson.after { capture("person").assign(nullObject) } } }
}

// The first lookup builds the picture; a later one fills the name and date.
private val blockedPerson = method("blockedRows") {
    strings("user id/phone-number is null/empty when trying to parse the id")
}.point { invokeStatic { paramCount(2); hasParam(Type.String); returns(USER) } }.next { resultOf(USER) }.captureAs("person")
