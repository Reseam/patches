// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.PrivacySettings
import app.reseam.patch.after
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.THREAD_SUMMARY
import app.reseam.patches.messenger.core.folderEnum
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val notifyRestricted = patch(MessengerPatchStrings.notifyRestricted) {
    description(MessengerPatchStrings.notifyRestrictedDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionPrivacy, PrivacySettings.notifyRestricted))

    execute {
        // The notification treats the restricted folder as Chats; mute is checked after it.
        gate(PrivacySettings.notifyRestricted) {
            notifiedFolder.after {
                whenEqual(capture("folder"), staticField(folderEnum.enumConstant("RESTRICTED"))) {
                    capture("folder").assign(staticField(folderEnum.enumConstant("INBOX")))
                }
            }
        }
    }
}

// The pushed notification's chat lookup, a coroutine Redex keeps by its name.
private val notifiedFolder = klass("com.facebook.messaging.msys.pushnotifications.protobufparsing.MsysNotificationParser\$getThreadLevelResult\$2").method("invokeSuspend")
    .point { field { owner(THREAD_SUMMARY); type(folderEnum.descriptor) } }
    .captureAs("folder")
