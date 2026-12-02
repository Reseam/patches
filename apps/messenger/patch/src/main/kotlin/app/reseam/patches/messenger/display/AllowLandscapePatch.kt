// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.settings.DisplaySettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.overrideFlag
import app.reseam.patches.messenger.core.serverFlags
import app.reseam.patches.messenger.core.signatureCheck

val allowLandscape = patch(MessengerPatchStrings.allowLandscape) {
    description(MessengerPatchStrings.allowLandscapeDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Appearance, MessengerStrings.sectionDisplay, DisplaySettings.allowLandscape))

    // Messenger's portrait lock: a screen that opts in is locked while this server flag is on.
    execute { overrideFlag(0x8105df00002bb0L, DisplaySettings.allowLandscape, false) }
}
