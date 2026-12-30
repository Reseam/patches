// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.point
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate

val playerLayoutInitializer = methodTarget("player layout initializer") {
    val previous = resources.id("player_control_previous_button_touch_area")
    method("player layout initializer") {
        flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        params()
        returns(Type.Void)
        literals(previous)
    }.method
}

fun MethodTarget.skipInflationWhen(
    resourceId: Long,
    setting: ToggleSetting,
) {
    gate(setting) {
        point("ViewStub inflate for $resourceId") {
            literal(resourceId)
        }.next { checkCast("android.view.ViewStub") }.next {
            invokeVirtual {
                params("android.view.ViewStub", Type.Int)
                returns(Type.Void)
            }
        }.skip()
    }
}
