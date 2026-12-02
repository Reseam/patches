// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.display.bindings.Display
import app.reseam.messenger.display.bindings.Header
import app.reseam.messenger.settings.HeaderSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val SCALE_TYPE = "Landroid/widget/ImageView\$ScaleType;"

val changeHeader = patch(MessengerPatchStrings.changeHeader) {
    description(MessengerPatchStrings.changeHeaderDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Appearance,
            MessengerStrings.sectionTheme,
            HeaderSettings.headerWords,
            HeaderSettings.headerFolder,
            HeaderSettings.headerColor,
            HeaderSettings.customHeaderColor,
            HeaderSettings.centerHeader,
        ),
    )

    execute {
        appEntry { Display.init(application) }
        wordmarkImage.captureArgumentAs("logo", 0).captureArgumentAs("scale", 1).before {
            capture("logo").assign(Header.logo(capture("logo")))
            whenEnabled(HeaderSettings.centerHeader) { capture("scale").assign(staticField(field(SCALE_TYPE, "CENTER", SCALE_TYPE))) }
        }
    }
}

private val wordmarkImage = method("wordmark") {
    name("render")
    accesses { owner(SCALE_TYPE); name("FIT_START") }
    accesses { owner(SCALE_TYPE); name("FIT_END") }
}.point { invokeStatic { hasParam("android.graphics.drawable.Drawable"); hasParam(SCALE_TYPE) } }
