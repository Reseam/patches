// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.display.bindings.Avatars
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.patch.before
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

val squareAvatars = patch(MessengerPatchStrings.squareAvatars) {
    description(MessengerPatchStrings.squareAvatarsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Appearance, MessengerStrings.sectionTheme, ThemeSettings.squareAvatars, ThemeSettings.roundAvatarCorners))

    execute {
        gate(ThemeSettings.squareAvatars) {
            roundingOptions.before {
                whenTrue(param(2)) {
                    param(2).assign(bool(false))
                    param(1).assign(Avatars.cornerRadius())
                }
            }
        }
    }
}

// Every circular image, profile pictures included, is drawn from these options; the shared circle too.
private val roundingOptions = method("roundingOptions") {
    inClass(klass("roundingOptions") { strings(", isForceRoundAtDecode=") })
    name("<init>")
}
