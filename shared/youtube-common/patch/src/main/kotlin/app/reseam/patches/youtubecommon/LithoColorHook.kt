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
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private const val PAINT = "android.graphics.Paint"
internal const val LINEAR_GRADIENT = "android.graphics.LinearGradient"

private val colorHooks = RunList<ExtMethod>()
private val gradientHooks = RunList<ExtMethod>()
private val textColorHooks = RunList<ExtMethod>()

/** Lets theme patches share the seams where Litho and RenderNext set a color. */
fun registerLithoColorHook(hook: ExtMethod) {
    colorHooks.add(hook)
}

/** The same for gradients. The hook is `(int[] colors, float[] positions) -> int[]`. */
fun registerLithoGradientHook(hook: ExtMethod) {
    gradientHooks.add(hook)
}

/** The same for text and for icons drawn in one color. */
fun registerLithoTextColorHook(hook: ExtMethod) {
    textColorHooks.add(hook)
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
        if (textColorHooks.values.isNotEmpty()) {
            elementTexts.points("element text color") { invokeDirect(textColorSpan) }.forEach { recolor(textColorHooks) }
            rollingCounts.points("rolling count color") { invokeVirtual(textPaintColor) }.forEach { recolor(textColorHooks) }
            listOf(elementIcons, elementImages).forEach { icons -> icons.points("element icon color") { invokeVirtual(iconColor) }.forEach { recolor(textColorHooks) } }
            if (elementVectors.all.isNotEmpty()) elementVectors.points("element vector color") { invokeDirect(blendColor) }.forEach { recolor(textColorHooks) }
        }
    }
}

internal fun PointTarget.recolor() = recolor(colorHooks)

private fun PointTarget.recolor(hooks: RunList<ExtMethod>) = captureArgumentAs("color", 1).before {
    capture("color").assign(hooks.values.fold(capture("color")) { color, hook -> call(hook, color) })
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

private val textColorSpan: MethodRefMatch.() -> Unit = { owner("android.text.style.ForegroundColorSpan"); name("<init>"); params(Type.Int) }

private val elementTexts = methods("element texts") {
    flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns(Type.CharSequence)
    calls(textColorSpan)
    custom { Type.Context in parameterTypes && "Ljava/util/Map;" in parameterTypes }
}

private const val TEXT_PAINT = "android.text.TextPaint"
private val textPaintColor: MethodRefMatch.() -> Unit = { owner(TEXT_PAINT); name("setColor"); params(Type.Int) }

private val rollingCounts = methods("rolling counts") {
    flags(AccessFlags.STATIC)
    params(TEXT_PAINT, Type.Int)
    calls(textPaintColor)
}

private val iconColor: MethodRefMatch.() -> Unit = { name("setColorFilter"); params(Type.Int, "android.graphics.PorterDuff\$Mode") }

private val elementIcons = methods("element icons") {
    flags(AccessFlags.STATIC)
    returns(Type.Void)
    paramCount(2)
    calls(iconColor)
    custom { parameterTypes.first() == "Landroid/graphics/drawable/Drawable;" && parameterTypes.last().startsWith("L") }
}

private val elementImages = methods("element images") {
    calls(iconColor)
    custom { "Landroid/graphics/Bitmap;" in parameterTypes && "Landroid/widget/ImageView\$ScaleType;" in parameterTypes }
}

private val blendColor: MethodRefMatch.() -> Unit = { owner("android.graphics.BlendModeColorFilter"); name("<init>") }

private val elementVectors = methods("element vectors") {
    flags(AccessFlags.STATIC)
    returns(Type.Void)
    paramCount(2)
    calls(blendColor)
    custom { parameterTypes.first() == "Landroid/graphics/drawable/VectorDrawable;" }
}
