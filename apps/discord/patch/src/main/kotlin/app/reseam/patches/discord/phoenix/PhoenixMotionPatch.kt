// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patches.discord.core.DISCORD

// Phoenix's motion engine can produce NaN, which Android rejects with a crash on the main thread. A skipped
// frame keeps the view's last value, as Discord already does for infinite values.
val phoenixMotionValues = patch {
    compatibleWith(DISCORD)

    execute {
        animatedPropertyWrite.before { whenTrue(isNaN(param(1))) { returnVoid() } }
        borderWidthWrite.before { whenTrue(isNaN(capture("width"))) { returnFalse() } }
    }
}

private fun CodeScope.isNaN(value: ValueRef) = callStatic("java.lang.Float", "isNaN", proto(Type.Boolean, Type.Float), value)

private val animatedProperties = klass("animatedProperties") {
    enumConstants("ALPHA", "TRANSLATION_X", "TRANSLATION_Y", "SCALE_X", "SCALE_Y", "ROTATION")
}

private val animatedPropertyWrite = method("animatedPropertyWrite") {
    inClass(animatedProperties)
    params(Type.View, Type.Float)
    returns(Type.Void)
}

private val motionValueWrite = method("motionValueWrite") {
    strings("paddingTop")
    params(Type.View, Type.Int, Type.Int)
    returns(Type.Boolean)
}

private val borderWidthWrite = motionValueWrite.point("borderWidthWrite") {
    invokeDirect { name("<init>"); params(Type.Float, Type.Int, Type.Object) }
}.captureArgumentAs("width", 1)
