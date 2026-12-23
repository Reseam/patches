// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.bundle

import app.reseam.bundle.bindings.Haptics
import app.reseam.patch.PatchRuntime
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.valueOf

/** Turns off the vibrations for taps and gestures. Timed and patterned ones stay: notifications, NFC and web pages use those. */
fun PatchRuntime.disableHaptics(setting: ToggleSetting) {
    Haptics.disabled.implement { returnValue(valueOf(setting)) }
    val redirected = bytecode.redirectInstanceCalls(
        Haptics.performHapticFeedback, Haptics.performHapticFeedbackWithFlags, Haptics.vibrate, Haptics.vibrateWithAttributes,
    )
    log.info("Redirected $redirected vibrations")
}
