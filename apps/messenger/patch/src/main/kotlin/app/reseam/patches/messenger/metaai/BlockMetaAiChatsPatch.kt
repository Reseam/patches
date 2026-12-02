// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.metaai

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.MetaAiSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.THREAD_KEY
import app.reseam.patches.messenger.core.chatLaunch
import app.reseam.patches.messenger.core.launchedThread
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

// Answering "handled" opens nothing. Groups with an AI in them still open.
val blockMetaAiChats = patch(MessengerPatchStrings.blockMetaAiChats) {
    description(MessengerPatchStrings.blockMetaAiChatsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.MetaAi, MessengerStrings.sectionMetaAi, MetaAiSettings.blockMetaAiChats))

    execute {
        gate(MetaAiSettings.blockMetaAiChats) {
            chatLaunch.before {
                val thread = param(3).field(launchedThread)
                whenNotNull(thread) {
                    whenTrue(thread.call(isAiThread)) {
                        whenNotEqual(thread.field(threadType), staticField(threadKeyType.enumConstant("GROUP_WITH_AI_BOT"))) { returnTrue() }
                    }
                }
            }
        }
    }
}

private val threadKeyType = klass("threadKeyType") { enumConstants("ONE_TO_ONE", "AI_BOT", "META_AI_SIDE_CHAT", "GEMSTONE", "OCCAMADILLO_GROUP") }

// Messenger's own check: AI bots, AI agents, Meta AI side chats and groups with an AI.
private val isAiThread = method("isAiThread") {
    inClass(klass(THREAD_KEY))
    returns(Type.Boolean)
    params()
    accesses { owner(threadKeyType.descriptor); name(threadKeyType.enumConstant("AI_PROFILE").name) }
    accesses { owner(threadKeyType.descriptor); name(threadKeyType.enumConstant("META_AI_SUPPORT_ASSISTANT").name) }
}

private val threadType = isAiThread.field("threadType") { owner(THREAD_KEY) }
