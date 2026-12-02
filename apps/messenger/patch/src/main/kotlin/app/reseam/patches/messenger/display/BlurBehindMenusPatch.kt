// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.display.bindings.Motion
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

// Menus and sheets are dialog fragments, which show their dialog through this call.
val blurBehindMenus = patch(MessengerPatchStrings.blurBehindMenus) {
    description(MessengerPatchStrings.blurBehindMenusDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Appearance, MessengerStrings.sectionTheme, ThemeSettings.blurBehindMenus))

    execute { log.info("Blur at ${bytecode.redirectCalls("android.app.Dialog", "show", Motion.show)} dialog shows") }
}
