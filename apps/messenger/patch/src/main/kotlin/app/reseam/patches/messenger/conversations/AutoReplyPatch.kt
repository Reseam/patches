// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.Replies
import app.reseam.messenger.settings.AutoReplySettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messageModel
import app.reseam.patches.messenger.core.messageText
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.notificationCreated
import app.reseam.patches.messenger.core.signatureCheck

val autoReply = patch(MessengerPatchStrings.autoReply) {
    description(MessengerPatchStrings.autoReplyDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, replySender)
    settings(
        messengerSettings,
        section(MessengerSettingsPages.Conversations, MessengerStrings.sectionAutoReply, AutoReplySettings.autoReply, AutoReplySettings.replyText, AutoReplySettings.replyToAny, AutoReplySettings.triggerWords),
    )

    execute { notificationCreated.after { Replies.received(messageModel.member("thread", param(1)), call(messageText, param(1))) } }
}
