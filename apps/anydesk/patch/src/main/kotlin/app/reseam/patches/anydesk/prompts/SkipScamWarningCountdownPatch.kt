// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.prompts

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.mainActivity

private const val COUNTDOWN_KEY = "skey_scam_timer_millis"
private const val LOCAL_COUNTDOWN_KEY = "skey_scam_local_timer_millis"

val skipScamWarningCountdown = patch(AnyDeskPatchStrings.skipScamWarningCountdown) {
    description(AnyDeskPatchStrings.skipScamWarningCountdownDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionPrompts, AnyDeskSettings.skipScamWarningCountdown))

    execute {
        gate(AnyDeskSettings.skipScamWarningCountdown) {
            scamWarningCountdown.before { capture("countdownMillis").assign(long(0)) }
            localScamWarningCountdown.before { capture("countdownMillis").assign(long(0)) }
        }
    }
}

/** Returns the countdown length that MainActivity puts under [key] in a scam warning's arguments. */
private fun countdown(label: String, key: String) = method(label) {
    inClass(mainActivity)
    strings(key)
}
    .point {
        invokeVirtual { owner("android.os.BaseBundle"); name("putLong") }
        argument(1) { string(key) }
    }
    .captureArgumentAs("countdownMillis", 2, Type.Long)

private val scamWarningCountdown = countdown("scamWarning", COUNTDOWN_KEY)
private val localScamWarningCountdown = countdown("localScamWarning", LOCAL_COUNTDOWN_KEY)
