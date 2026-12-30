// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.Chat
import app.reseam.messenger.chat.bindings.MessageActions
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.overrideFlag
import app.reseam.patches.messenger.core.serverFlags
import app.reseam.patches.messenger.core.signatureCheck

val customizeMessageActions = patch(MessengerPatchStrings.customizeMessageActions) {
    description(MessengerPatchStrings.customizeMessageActionsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.customizeMessageActions, ConversationSettings.chooseMessageActions))

    execute {
        appEntry { Chat.init(application) }
        onAction(ConversationSettings.chooseMessageActions) { MessageActions.chooseMessageActions(activity) }
        // The menu keeps the first rows and moves the rest into More, unless it shows them all in one list.
        messageActions.points { invokeStatic { params(IMMUTABLE_LIST); returns(IMMUTABLE_LIST) } }.all.last()
            .next { resultOf() }.captureAs("rows").after { capture("rows").assign(MessageActions.arrange(capture("rows"))) }
        val rows = klass(messageActions.returnType).fieldOfType(IMMUTABLE_LIST)
        messageActions.after {
            whenTrue(thisObject.field(showsAllActions)) { result.set(rows, MessageActions.arrange(result.field(rows))) }
        }
        // Messenger's test that moves three actions to the top of the More sheet, out of the chosen order.
        overrideFlag(0x10103ed00003719L, ConversationSettings.customizeMessageActions, false)

        MessageActions.actionOf.implement { returnValue(param(0).cast(rowAction.owner).field(rowAction)) }
    }
}

private val messageActions = method("messageActions") {
    strings("menuItems")
    paramCount(2)
    param(1, "java.util.EnumMap")
}

private val showsAllActions = messageActions.field("showsAllActions") { owner(messageActions.owner); type(Type.Boolean) }

private val rowAction = klass("messageActionRow") { strings("listener", "title", "type") }.method("<init>")
    .point { string("type") }.next { opcode(Opcode.IPUT_OBJECT) }.field("rowAction")
