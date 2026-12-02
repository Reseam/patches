// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.navigation

import app.reseam.messenger.navigation.bindings.Tabs
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NavigationSettings
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

val hideTabBadges = patch(MessengerPatchStrings.hideTabBadges) {
    description(MessengerPatchStrings.hideTabBadgesDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Navigation,
            MessengerStrings.sectionNavigation,
            NavigationSettings.hideTabBadges,
            NavigationSettings.keepChatsBadge,
            NavigationSettings.keepPeopleBadge,
            NavigationSettings.keepNotificationsBadge,
            NavigationSettings.keepMenuBadge,
            NavigationSettings.hideReelsBadge,
        ),
    )

    execute {
        tabBadge.before { whenTrue(Tabs.hidesBadge(param(0))) { returnValue(staticField(noBadge)) } }
        gate(NavigationSettings.hideReelsBadge) {
            pluginGates("com.facebook.messaging.reels.plugins.badge.unseen.UnreadReelsBadgeImplementation").forEach { alwaysReturn(false) }
        }
    }
}

private val tabBadge = method("tabBadge") {
    strings("null cannot be cast to non-null type com.facebook.messaging.nativepagereply.toolstab.badgecontroller.ToolsTabBadgeController")
}

// Every tab without a badge gets this controller.
private val noBadge = tabBadge.point { opcode(Opcode.SGET_OBJECT); field { type(tabBadge.returnType) } }.field()
