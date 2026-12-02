// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.Calls
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val confirmCalls = patch(MessengerPatchStrings.confirmCalls) {
    description(MessengerPatchStrings.confirmCallsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.confirmCalls))

    execute {
        listOf(audioCallTap, videoCallTap).forEach { tap ->
            tap.before { whenTrue(Calls.asksFirst(thisObject, param(0), param(1), param(2))) { returnVoid() } }
        }
        // Both listeners implement the call-button listener interface that declares this tap.
        val listener = audioCallTap.method.classDef.interfaces.first { bytecode.findClass(it)?.method(audioCallTap.name, audioCallTap.proto) != null }
        Calls.placeCall.implement {
            param(0).cast(listener).callInterface(listener, audioCallTap.name, audioCallTap.proto, param(1), param(2), param(3))
            returnVoid()
        }
    }
}

private val audioCallTap = method("audioCallTap") { strings("VoipCallTitlebarButtonListener can only handle voip (audio) call actions") }

private val videoCallTap = method("videoCallTap") { strings("VideoCallTitlebarButtonListener can only handle video call actions") }
