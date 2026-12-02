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

val hideTabBarOnScroll = patch(MessengerPatchStrings.hideTabBarOnScroll) {
    description(MessengerPatchStrings.hideTabBarOnScrollDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, serverFlags)
    settings(messengerSettings, section(MessengerSettingsPages.Navigation, MessengerStrings.sectionNavigation, NavigationSettings.hideTabBarOnScroll))

    execute {
        overrideFlag(0x01010390000333f8L, NavigationSettings.hideTabBarOnScroll, true)
        overrideFlag(0x01010390000033f7L, NavigationSettings.hideTabBarOnScroll, true)
        // The home screen's builder only lets the bar slide in its overlay layout, which this flag picks.
        overrideFlag(0x01010559000b4714L, NavigationSettings.hideTabBarOnScroll, true)
    }
}
