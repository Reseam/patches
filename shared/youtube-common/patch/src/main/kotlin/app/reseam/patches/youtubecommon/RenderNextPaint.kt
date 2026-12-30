// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.ref
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.points

const val RENDER_NEXT_PAINT_UNIT = "Lcom/google/android/libraries/multiplatform/elements/paintunit/PaintUnit;"
private const val CANVAS = "android.graphics.Canvas"
private const val COLORS = "[I"
private const val POSITIONS = "[F"

internal fun PatchRuntime.hookRenderNextColors() =
    bytecode.classesImplementing(RENDER_NEXT_PAINT_UNIT)
        .flatMap { unit -> klass(unit.descriptor).methods("RenderNext paint") { params(CANVAS); returns(Type.Void); calls(paintSetColor) }.all }
        .forEach { draw -> draw.points("RenderNext color") { invokeVirtual(paintSetColor) }.forEach { recolor() } }

internal fun PatchRuntime.hookRenderNextGradients() {
    gradientReaders.all.filter { it.name != "<init>" }.forEach { reader ->
        val fields = checkNotNull(bytecode.findClass(reader.owner)).instanceFields
        val colors = fields.singleOrNull { it.fieldType == COLORS }?.ref ?: return@forEach
        val positions = fields.singleOrNull { it.fieldType == POSITIONS }?.ref ?: return@forEach
        reader.after { thisObject.set(colors, recoloredStops(thisObject.field(colors), thisObject.field(positions))) }
    }
    imageFades.points("RenderNext image fade") { invokeDirect { owner(LINEAR_GRADIENT); name("<init>") } }.forEach {
        captureArgumentAs("colors", 5).captureArgumentAs("positions", 6).before {
            capture("colors").assign(recoloredStops(capture("colors"), capture("positions")))
        }
    }
}

private val gradientReaders = methods("RenderNext gradient readers") {
    params("com.google.android.libraries.multiplatform.elements.paintunit.ShaderUniformReader")
    returns(Type.Void)
}

private val imageFades = methods("RenderNext image fades") {
    params("android.graphics.RectF", Type.Boolean, Type.Boolean)
    returns(Type.Void)
    calls { owner(LINEAR_GRADIENT); name("<init>") }
}
