// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.links

import app.reseam.messenger.settings.LinkSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val openLinksExternally = patch(MessengerPatchStrings.openLinksExternally) {
    description(MessengerPatchStrings.openLinksExternallyDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, browserRoutes)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionLinks, LinkSettings.openLinksExternally))
}
