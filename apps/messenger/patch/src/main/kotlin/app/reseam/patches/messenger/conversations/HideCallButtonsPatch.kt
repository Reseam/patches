// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.CallButtons
import app.reseam.messenger.chat.bindings.Calls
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
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

// Calls still ring, and a call in progress keeps its Join button.
val hideCallButtons = patch(MessengerPatchStrings.hideCallButtons) {
    description(MessengerPatchStrings.hideCallButtonsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.hideCallButtons))

    execute {
        listOf(audioCallButton, videoCallButton).forEach { it.after { CallButtons.mark(result) } }
        mergedAudioButton.after { CallButtons.mark(thisObject) }
        gate(ConversationSettings.hideCallButtons) {
            listOf("audio_call_button", "video_call_button").forEach { titleBarButton(it).skip() }
            callBar.after { returnValue(CallButtons.withoutCalls(result)) }
            // An empty list of call buttons is how Messenger shows a chat without calls.
            listOf(audioCallButton, videoCallButton).forEach { button ->
                newMessageCalls.point { calls(button) }.next { resultOf() }.captureAs("button").after { capture("button").assign(nullObject) }
            }
        }
    }
}

private val titleBarButtons = method("titleBarButtons") { strings("call_request_button") }

private fun titleBarButton(tag: String) = titleBarButtons.point { string(tag) }.next { invokeVirtual { name("add") } }

private val audioCallButton = method("audioCallButton") { strings("audio_call_button_green_dot") }

private val callBar = method("callBar") {
    returns(IMMUTABLE_LIST)
    calls(audioCallButton)
}

// The bar builds the video button beside the audio one; it takes one argument fewer.
private val videoCallButton = callBar.point { invokeVirtual { returns(audioCallButton.returnType); paramCount(4) } }.callee("videoCallButton")

// The newer bar can wrap the audio button in a merged button of its own class.
private val mergedAudioButton = callBar.point { string("merged_audio") }.next { invokeDirect { name("<init>") } }.callee("mergedAudioButton")

private val newMessageCalls = method("newMessageCalls") {
    returns(Type.Void)
    paramCount(1)
    calls(audioCallButton)
}
