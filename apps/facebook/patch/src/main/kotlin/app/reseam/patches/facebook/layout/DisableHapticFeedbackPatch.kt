// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.layout

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.InterfaceSettings
import app.reseam.facebook.ui.bindings.Haptics
import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

// Timed and patterned vibrations stay: notifications, NFC and web pages use those, not taps.
val disableHapticFeedback = patch(FacebookPatchStrings.disableHapticFeedback) {
    description(FacebookPatchStrings.disableHapticFeedbackDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Appearance, FacebookStrings.sectionInterface, InterfaceSettings.disableHaptics))

    execute {
        val views = bytecode.redirectCalls(Type.View, "performHapticFeedback", Haptics.performHapticFeedback) +
            bytecode.redirectCalls(Type.View, "performHapticFeedback", Haptics.performHapticFeedbackWithFlags)
        val vibrations = bytecode.redirectCalls("android.os.Vibrator", "vibrate", Haptics.vibrate) +
            bytecode.redirectCalls("android.os.Vibrator", "vibrate", Haptics.vibrateWithAttributes)
        log.info("Redirected $views view haptics and $vibrations vibrations")
    }
}
