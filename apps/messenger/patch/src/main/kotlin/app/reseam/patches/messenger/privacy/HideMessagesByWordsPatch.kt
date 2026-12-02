// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.privacy.bindings.Messages
import app.reseam.messenger.settings.MessageSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messageText
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.newMessageNotification
import app.reseam.patches.messenger.core.notifiedMessage
import app.reseam.patches.messenger.core.signatureCheck

val hideMessagesByWords = patch(MessengerPatchStrings.hideMessagesByWords) {
    description(MessengerPatchStrings.hideMessagesByWordsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, messageRows)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionMessages, MessageSettings.hideMessagesByWords, MessageSettings.hiddenWords))

    execute {
        newMessageNotification.before {
            whenTrue(Messages.hidesText(call(messageText, param(1).field(notifiedMessage)))) { returnVoid() }
        }
    }
}
