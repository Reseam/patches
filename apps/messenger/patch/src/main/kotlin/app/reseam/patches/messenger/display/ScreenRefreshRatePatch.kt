// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.display.bindings.Screens
import app.reseam.messenger.settings.DisplaySettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val screenRefreshRate = patch(MessengerPatchStrings.screenRefreshRate) {
    description(MessengerPatchStrings.screenRefreshRateDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Appearance, MessengerStrings.sectionDisplay, DisplaySettings.refreshRate))

    execute { appEntry { Screens.initScreens(application) } }
}
