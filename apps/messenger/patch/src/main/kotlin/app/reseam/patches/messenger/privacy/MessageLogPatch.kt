// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.privacy.bindings.MessageLog
import app.reseam.messenger.privacy.bindings.Privacy
import app.reseam.messenger.settings.MessageSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messageModel
import app.reseam.patches.messenger.core.messageText
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.newMessageNotification
import app.reseam.patches.messenger.core.notificationCreated
import app.reseam.patches.messenger.core.notificationModel
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.messenger.core.threadSummaryModel

val messageLog = patch(MessengerPatchStrings.messageLog) {
    description(MessengerPatchStrings.messageLogDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(
        messengerSettings,
        section(MessengerSettingsPages.Privacy, MessengerStrings.sectionMessages, MessageSettings.messageLog, MessageSettings.viewMessageLog, MessageSettings.clearMessageLog),
    )

    execute {
        appEntry { Privacy.init(application) }
        onAction(MessageSettings.viewMessageLog) { MessageLog.show(activity) }
        onAction(MessageSettings.clearMessageLog) { MessageLog.clear() }
        notificationCreated.after {
            val message = param(1)
            MessageLog.captured(
                messageModel.member("id", message),
                call(messageText, message),
                messageModel.member("time", message),
                messageModel.member("sender", message),
                threadSummaryModel.member("name", param(2)),
            )
        }
        // An unsend arrives as a notification of its own, carrying the original's id.
        newMessageNotification.before {
            MessageLog.unsent(notificationModel.member("id", param(1)), notificationModel.member("unsentAt", param(1)))
        }
    }
}
