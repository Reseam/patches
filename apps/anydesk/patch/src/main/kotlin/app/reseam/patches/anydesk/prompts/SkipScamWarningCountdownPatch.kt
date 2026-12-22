// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.prompts

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings

val skipScamWarningCountdown = patch(AnyDeskPatchStrings.skipScamWarningCountdown) {
    description(AnyDeskPatchStrings.skipScamWarningCountdownDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionPrompts, AnyDeskSettings.skipScamWarningCountdown))

    execute {
        gate(AnyDeskSettings.skipScamWarningCountdown) {
            scamWarnings.forEach {
                point { invokeVirtual { name("putLong") } }
                    .captureArgumentAs("countdownMillis", 2, Type.Long)
                    .before { capture("countdownMillis").assign(long(0)) }
            }
        }
    }
}

private val scamWarnings = methods("scamWarnings") {
    inClass(klass("com.anydesk.anydeskandroid.gui.activity.MainActivity"))
    stringsStartingWith("skey_scam")
    calls { name("putLong") }
}
