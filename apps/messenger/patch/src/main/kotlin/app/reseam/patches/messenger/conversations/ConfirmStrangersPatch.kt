// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.Chat
import app.reseam.messenger.chat.bindings.Strangers
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.bind
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.THREAD_KEY
import app.reseam.patches.messenger.core.USER
import app.reseam.patches.messenger.core.USER_KEY
import app.reseam.patches.messenger.core.composeSend
import app.reseam.patches.messenger.core.messageModel
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.messenger.core.userKeyId

val confirmStrangers = patch(MessengerPatchStrings.confirmStrangers) {
    description(MessengerPatchStrings.confirmStrangersDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.confirmStrangers))

    execute {
        appEntry { Chat.init(application) }
        composeSend.before { whenTrue(Strangers.holdsSend(param(0))) { returnVoid() } }

        val chat = composeChat.type
        val compose = composeSend.parameterTypes[0]
        Strangers.chatOf.implement {
            whenNull(param(0)) { returnNull() }
            returnValue(param(0).cast(compose).field(composeChat))
        }
        Strangers.threadOf.implement { returnValue(param(0).cast(chat).field(klass(chat).fieldOfType(THREAD_KEY))) }
        Strangers.relationshipOf.implement { returnValue(chatModel.member("relationship", param(0).cast(chat))) }
        Strangers.otherIdOf.implement { returnValue(chatModel.member("otherId", param(0).cast(chat))) }
        Strangers.messagesOf.implement { returnValue(chatModel.member("messages", param(0).cast(chat))) }
        Strangers.senderIdOf.implement { returnValue(messageModel.member("senderId", param(0))) }
    }
}

// The compose screen's chat context: the field read just before its ThreadKey.
private val composeChat = composeSend.point { field { type(THREAD_KEY) } }.previous { opcode(Opcode.IGET_OBJECT) }.field("composeChat")

// Written as FRIENDS, FOLLOWER or CONNECTION when the user is parceled.
private val relationship = method("userParcel") { strings("tmp_value") }.point { string("FRIENDS") }
    .previous { field { owner(USER); type("java.lang.Integer") } }
    .field("relationship")

private val chatContext = classTarget("composeChatClass") { bytecode.findClass(composeChat.type)!! }

private val chatModel = bind("composeChat") {
    fromClass(chatContext)
    member("relationship") { field(USER); field(relationship) }
    member("otherId") { field(USER); field(USER_KEY); field(userKeyId) }
    member("messages") { field("com.facebook.messaging.model.messages.MessagesCollection"); field(IMMUTABLE_LIST) }
}
