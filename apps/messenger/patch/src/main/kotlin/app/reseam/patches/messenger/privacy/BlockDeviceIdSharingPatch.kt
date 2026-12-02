// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.PrivacySettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val blockDeviceIdSharing = patch(MessengerPatchStrings.blockDeviceIdSharing) {
    description(MessengerPatchStrings.blockDeviceIdSharingDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionPrivacy, PrivacySettings.blockDeviceIdSharing))

    execute {
        // Lists installed Meta apps, asks their providers for the shared phone ID and broadcasts for it.
        gate(PrivacySettings.blockDeviceIdSharing) { phoneIdSync.alwaysReturn() }
    }
}

private val phoneIdSync = method("phoneIdSync") {
    inClass(klass("phoneIdRequester") { strings("PhoneIdRequester") })
    params(Type.String)
    returns(Type.Void)
}
