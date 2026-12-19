// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.misc.devmenu

import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.instagram.settings.DeveloperSettings
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val enableDeveloperMenu = patch(InstagramPatchStrings.enableDeveloperMenu) {
    description(InstagramPatchStrings.enableDeveloperMenuDescription)
    compatibleWith(INSTAGRAM)
    enabledByDefault(false)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramStrings.sectionDeveloper, DeveloperSettings.unlockDeveloperOptions))

    execute {
        gate(DeveloperSettings.unlockDeveloperOptions) {
            developerMenuGate.alwaysReturn(true)
        }
    }
}

// Long-pressing Home checks the same gate before it opens the menu.
private val developerMenuGate = method("internalSettings") {
    strings("Internal Settings are only accessible to employees and test accounts.")
}.point { invokeStatic { params(USER_SESSION); returns(Type.Boolean) } }
    .callee("developerMenuGate")
