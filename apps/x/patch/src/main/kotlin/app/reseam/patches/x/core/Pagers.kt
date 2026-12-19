// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate

private val pagerState = klass("pagerState") { strings(" is not within the range -0.5 to 0.5") }

val horizontalPager = pager("Horizontal")

val verticalPager = pager("Vertical")

/** Stops swipes on the [pager] this method draws while [setting] is on. X still scrolls it from code, as it does when a tab is tapped. */
fun MethodTarget.disablePagerSwipes(pager: MethodTarget, setting: ToggleSetting) = gate(setting) {
    point { calls(pager) }
        .captureArgumentAs("userScrollEnabled", pager.parameterTypes.indexOf(Type.Boolean))
        .before { capture("userScrollEnabled").assign(bool(false)) }
}

private fun pager(orientation: String) = method("pager$orientation") {
    param(0, pagerState.descriptor)
    // The count of pages to keep around, which X's second horizontal pager leaves out.
    param(4, Type.Int)
    hasParam(Type.Boolean)
    accesses { name(orientation) }
}
