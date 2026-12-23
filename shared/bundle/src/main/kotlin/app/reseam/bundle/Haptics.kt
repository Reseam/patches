// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Haptics")

package app.reseam.bundle

import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import app.reseam.runtime.Export

/** Whether the app's setting turns vibrations off; its patch provides the body. */
@Export external fun disabled(): Boolean

@Export
fun performHapticFeedback(view: View, feedback: Int): Boolean = !disabled() && view.performHapticFeedback(feedback)

@Export(name = "performHapticFeedbackWithFlags")
fun performHapticFeedback(view: View, feedback: Int, flags: Int): Boolean =
    !disabled() && view.performHapticFeedback(feedback, flags)

@Export
fun vibrate(vibrator: Vibrator, effect: VibrationEffect) {
    if (!disabled()) vibrator.vibrate(effect)
}

@Export(name = "vibrateWithAttributes")
fun vibrate(vibrator: Vibrator, effect: VibrationEffect, attributes: VibrationAttributes) {
    if (!disabled()) vibrator.vibrate(effect, attributes)
}
