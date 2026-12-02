// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.navigation

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NavigationSettings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

// Screen readers keep the content description.
val hideTabLabels = patch(MessengerPatchStrings.hideTabLabels) {
    description(MessengerPatchStrings.hideTabLabelsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Navigation, MessengerStrings.sectionNavigation, NavigationSettings.hideTabLabels))

    execute { gate(NavigationSettings.hideTabLabels) { tabDescription.before { param(2).assign(string("")) } } }
}

private val tabDescription = method("tabDescription") {
    name("<init>")
    strings("tabIconContentDescription", "title")
}
