// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.display.bindings.Screens
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.PrivacySettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.FRAGMENT
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.chatFragment
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

// Only while a chat is in front, so Chats and the rest of the app stay capturable.
val blockChatScreenshots = patch(MessengerPatchStrings.blockChatScreenshots) {
    description(MessengerPatchStrings.blockChatScreenshotsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionPrivacy, PrivacySettings.blockChatScreenshots))

    execute {
        gate(PrivacySettings.blockChatScreenshots) {
            mapOf("onResume" to true, "onPause" to false).forEach { (lifecycle, secure) ->
                chatLifecycle(lifecycle).after {
                    Screens.secureChat(thisObject.callVirtual(FRAGMENT, "getContext", proto(Type.Context)), bool(secure))
                }
            }
        }
    }
}

private fun chatLifecycle(name: String) = method("chat $name") {
    inClass(chatFragment)
    name(name)
    params()
}
