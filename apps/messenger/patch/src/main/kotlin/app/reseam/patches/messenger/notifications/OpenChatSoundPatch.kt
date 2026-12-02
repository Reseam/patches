// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.USER_SESSION
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val openChatSound = patch(MessengerPatchStrings.openChatSound) {
    description(MessengerPatchStrings.openChatSoundDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Notifications, MessengerStrings.sectionNotifications, NotificationSettings.openChatSound))

    execute {
        gate(NotificationSettings.openChatSound) {
            openChatSoundCheck.captureArgumentAs("sounds", 0).after {
                whenTrue(capture("sounds").call(inAppSoundsOn, param(0))) {
                    capture("sounds").call(playSound, param(0), string("in_app_notification"))
                }
            }
        }
    }
}

private val incomingSound = method("incomingSound") { strings("Play sound", "notif_processing") }

// In the open chat Messenger asks whether in-app sounds are on and drops the answer; likes and stickers have their own.
private val openChatSoundCheck = incomingSound.point { invokeVirtual { params(USER_SESSION); returns(Type.Boolean) } }

private val inAppSoundsOn = openChatSoundCheck.callee("inAppSoundsOn")

private val playSound = incomingSound.point { invokeVirtual { params(USER_SESSION, Type.String); returns(Type.Void) } }.callee("playSound")
