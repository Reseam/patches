// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.PrivacySettings
import app.reseam.patch.Type
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val skipPasskey = patch(MessengerPatchStrings.skipPasskey) {
    description(MessengerPatchStrings.skipPasskeyDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionPrivacy, PrivacySettings.skipPasskey))

    execute {
        // Without a credential provider, sign-in falls back to approving it on another device.
        gate(PrivacySettings.skipPasskey) { credentialProviders.forEach { alwaysReturn(false) } }
    }
}

private val credentialProviders = methods("credentialProviders") {
    name("isAvailableOnDevice")
    params()
    returns(Type.Boolean)
    custom { instructionCount > 0 }
}
