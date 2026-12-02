// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.navigation

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NavigationSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.overrideFlag
import app.reseam.patches.messenger.core.serverFlags
import app.reseam.patches.messenger.core.signatureCheck

val floatingTabBar = patch(MessengerPatchStrings.floatingTabBar) {
    description(MessengerPatchStrings.floatingTabBarDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Navigation, MessengerStrings.sectionNavigation, NavigationSettings.floatingTabBar))

    execute { overrideFlag(0x010105590001470eL, NavigationSettings.floatingTabBar, true) }
}
