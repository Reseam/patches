// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private val TWICE_THE_SPEED = 2.0f.toRawBits().toLong()

internal val tapAndHoldSpeed = method("tap and hold playback speed") {
    name("run")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(Type.Void)
    params()
    literals(TWICE_THE_SPEED)
    calls(MethodRef("Landroid/os/Handler;", "removeCallbacks", "(Ljava/lang/Runnable;)V"))
}

internal val tapAndHoldSpeedLiteral = tapAndHoldSpeed.point("tap and hold speed literal") {
    opcode(Opcode.CONST_HIGH16)
    literal(TWICE_THE_SPEED)
}
