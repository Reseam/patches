// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val hideRecentPhotoCard = patch(MessengerPatchStrings.hideRecentPhotoCard) {
    description(MessengerPatchStrings.hideRecentPhotoCardDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.hideRecentPhotoCard))

    execute { gate(ConversationSettings.hideRecentPhotoCard) { recentMediaDetector.alwaysReturn() } }
}

// The card's detector reads the newest photo from the media store; without it nothing is offered.
private val recentMediaDetector = method("recentMediaDetector") {
    inClass(klass("quickSendDetection") { strings("QuickSendMediaDetection") })
    accesses { owner("android.provider.MediaStore\$Images\$Media"); name("EXTERNAL_CONTENT_URI") }
}
