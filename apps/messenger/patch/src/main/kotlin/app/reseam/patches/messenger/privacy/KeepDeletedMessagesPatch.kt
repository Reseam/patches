// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.settings.MessageSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val keepDeletedMessages = patch(MessengerPatchStrings.keepDeletedMessages) {
    description(MessengerPatchStrings.keepDeletedMessagesDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, messageRows)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionMessages, MessageSettings.keepDeletedMessages))
}
