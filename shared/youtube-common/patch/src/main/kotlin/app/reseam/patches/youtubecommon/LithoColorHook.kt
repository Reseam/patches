// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.PointTarget
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.ref
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private const val PAINT = "android.graphics.Paint"
private const val CANVAS = "android.graphics.Canvas"
private const val LINEAR_GRADIENT = "android.graphics.LinearGradient"
private const val PAINT_UNIT = "Lcom/google/android/libraries/multiplatform/elements/paintunit/PaintUnit;"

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
        // A RenderNext gradient reads its stops from native code, when it is made and when it is used again.
        renderNextGradients.all.filter { it.name != "<init>" }.forEach { gradient ->
            val fields = checkNotNull(bytecode.findClass(gradient.owner)).instanceFields
            val colors = fields.singleOrNull { it.fieldType == "[I" }?.ref ?: return@forEach
            val positions = fields.singleOrNull { it.fieldType == "[F" }?.ref ?: return@forEach
            gradientHooks.values.forEach { hook ->
                gradient.after { thisObject.set(colors, call(hook, thisObject.field(colors), thisObject.field(positions))) }
            }
        }

        // Its border image processor fades an image into the color around it, as the row under a feed card's title.
        renderNextBorderGradients.points("RenderNext border gradient") { invokeDirect { owner(LINEAR_GRADIENT); name("<init>") } }.forEach {
            captureArgumentAs("colors", 5).captureArgumentAs("positions", 6).before {
                capture("colors").assign(gradientHooks.values.fold(capture("colors")) { colors, hook -> call(hook, colors, capture("positions")) })
            }
        }

        val hooks = colorHooks.values
        if (hooks.isEmpty()) return@afterDependents
        val recolor: PointTarget.() -> Unit = {
            captureArgumentAs("color", 1).before {
                capture("color").assign(hooks.fold(capture("color")) { color, hook -> call(hook, color) })
            }
        }

        lithoOnBoundsChange.point("lithoPaintSetColor") { invokeVirtual(paintSetColor) }.recolor()
        // RenderNext, the app's other renderer, draws the fill and the border of a node as paint units.
        bytecode.classesImplementing(PAINT_UNIT)
            .flatMap { unit -> klass(unit.descriptor).methods("RenderNext paint") { params(CANVAS); returns(Type.Void); calls(paintSetColor) }.all }
            .forEach { draw -> draw.points("renderNextPaintSetColor") { invokeVirtual(paintSetColor) }.forEach(recolor) }
    }
}

private val paintSetColor: MethodRefMatch.() -> Unit = { owner(PAINT); name("setColor"); params(Type.Int); returns(Type.Void) }

private val renderNextGradients = methods("RenderNext gradients") {
    params("com.google.android.libraries.multiplatform.elements.paintunit.ShaderUniformReader")
    returns(Type.Void)
}

private val renderNextBorderGradients = methods("RenderNext border gradients") {
    params("android.graphics.RectF", Type.Boolean, Type.Boolean)
    returns(Type.Void)
    calls { owner(LINEAR_GRADIENT); name("<init>") }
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
    calls(paintSetColor)
}
