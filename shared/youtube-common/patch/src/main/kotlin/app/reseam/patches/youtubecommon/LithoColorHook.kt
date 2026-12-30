// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.PointTarget
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private const val PAINT = "android.graphics.Paint"
internal const val LINEAR_GRADIENT = "android.graphics.LinearGradient"

private val colorHooks = RunList<ExtMethod>()
private val gradientHooks = RunList<ExtMethod>()

/** Lets theme patches share the seams where Litho and RenderNext set a color. */
fun registerLithoColorHook(hook: ExtMethod) {
    colorHooks.add(hook)
}

/** The same for gradients. The hook is `(int[] colors, float[] positions) -> int[]`. */
fun registerLithoGradientHook(hook: ExtMethod) {
    gradientHooks.add(hook)
}

val lithoColorHook = patch {
    afterDependents {
        if (gradientHooks.values.isNotEmpty()) {
            lithoLinearGradient.before { param(4).assign(recoloredStops(param(4), param(5))) }
            hookRenderNextGradients()
        }
        if (colorHooks.values.isNotEmpty()) {
            lithoOnBoundsChange.point("lithoPaintSetColor") { invokeVirtual(paintSetColor) }.recolor()
            hookRenderNextColors()
        }
    }
}

internal fun PointTarget.recolor() = captureArgumentAs("color", 1).before {
    capture("color").assign(colorHooks.values.fold(capture("color")) { color, hook -> call(hook, color) })
}

internal fun CodeScope.recoloredStops(colors: ValueRef, positions: ValueRef): ValueRef =
    gradientHooks.values.fold(colors) { stops, hook -> call(hook, stops, positions) }

internal val paintSetColor: MethodRefMatch.() -> Unit = { owner(PAINT); name("setColor"); params(Type.Int); returns(Type.Void) }

private val lithoLinearGradient = method("lithoLinearGradient") {
    flags(AccessFlags.STATIC)
    returns(LINEAR_GRADIENT)
    params(Type.Float, Type.Float, Type.Float, Type.Float, "[I", "[F")
}

private val lithoOnBoundsChange = method("lithoOnBoundsChange") {
    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params("android.graphics.Rect")
    returns(Type.Void)
    calls(paintSetColor)
}
