// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private const val PAINT = "android.graphics.Paint"

private val colorHooks = RunList<ExtMethod>()
private val gradientHooks = RunList<ExtMethod>()

/** Lets theme patches share the one Paint.setColor seam used by Litho components. */
fun registerLithoColorHook(hook: ExtMethod) {
    colorHooks.add(hook)
}

/** The same for the gradients Litho paints. The hook is `(int[] colors, float[] positions) -> int[]`. */
fun registerLithoGradientHook(hook: ExtMethod) {
    gradientHooks.add(hook)
}

val lithoColorHook = patch {
    afterDependents {
        gradientHooks.values.forEach { hook -> lithoLinearGradient.before { param(4).assign(call(hook, param(4), param(5))) } }

        val hooks = colorHooks.values
        if (hooks.isEmpty()) return@afterDependents

        lithoOnBoundsChange
            .point("lithoPaintSetColor") {
                invokeVirtual {
                    owner(PAINT)
                    name("setColor")
                    params(Type.Int)
                    returns(Type.Void)
                }
            }
            .captureArgumentAs("color", 1)
            .before {
                capture("color").assign(hooks.fold(capture("color")) { color, hook -> call(hook, color) })
            }
    }
}

private val lithoLinearGradient = method("lithoLinearGradient") {
    flags(AccessFlags.STATIC)
    returns("android.graphics.LinearGradient")
    params(Type.Float, Type.Float, Type.Float, Type.Float, "[I", "[F")
}

private val lithoOnBoundsChange = method("lithoOnBoundsChange") {
    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params("android.graphics.Rect")
    returns(Type.Void)
    calls { owner("Landroid/graphics/Paint;"); name("setColor"); params(Type.Int); returns(Type.Void) }
}
