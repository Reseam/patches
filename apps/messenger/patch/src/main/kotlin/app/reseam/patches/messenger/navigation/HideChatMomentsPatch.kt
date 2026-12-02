// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.navigation

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NavigationSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

val hideChatMoments = patch(MessengerPatchStrings.hideChatMoments) {
    description(MessengerPatchStrings.hideChatMomentsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Navigation, MessengerStrings.sectionNavigation, NavigationSettings.hideChatMoments))

    execute {
        gate(NavigationSettings.hideChatMoments) {
            pluginGates("com.facebook.messaging.navigation.plugins.momentsfolder.folderitem.MomentsFolderItem").forEach { alwaysReturn(false) }
        }
    }
}
