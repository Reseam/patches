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
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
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
        messageActions.after { MessageActions.arrange(result) }
        // Messenger's test that moves three actions to the top of the More sheet, out of the chosen order.
        overrideFlag(0x10103ed00003719L, ConversationSettings.customizeMessageActions, false)

        // The result holds every action in order and how many show in the row before More.
        val menu = messageActions.returnType
        val actions = klass(menu).fieldOfType(IMMUTABLE_LIST)
        val inline = klass(menu).fieldOfType(Type.Int)
        MessageActions.actionsOf.implement {
            whenNull(param(0)) { returnNull() }
            returnValue(param(0).cast(menu).field(actions))
        }
        MessageActions.setActions.implement {
            param(0).cast(menu).set(actions, param(1))
            returnVoid()
        }
        MessageActions.inlineCount.implement { returnValue(param(0).cast(menu).field(inline)) }
        MessageActions.setInlineCount.implement {
            param(0).cast(menu).set(inline, param(1))
            returnVoid()
        }
    }
}

private val messageActions = method("messageActions") {
    strings("menuItems")
    paramCount(2)
    param(1, "java.util.EnumMap")
}
