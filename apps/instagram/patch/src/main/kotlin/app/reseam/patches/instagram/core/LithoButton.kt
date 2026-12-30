// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.core

import app.reseam.patch.CodeScope
import app.reseam.patch.PointTarget
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point

internal val reelsRepostIcon = method("reelsRepostIcon") { strings("clips_ufi_repost_button_component") }

internal val lithoComponent get() = reelsRepostIcon.method.returnType

internal val lithoScope get() = reelsRepostIcon.method.parameterTypes.single()

internal val reelsShareIcon = method("reelsShareIcon") {
    strings("clips_ufi_share_button_component")
    returns(lithoComponent)
}

private val imageCreated = reelsShareIcon.point("imageCreated") { invokeDirect { hasParam(DRAWABLE); hasParam(SCALE_TYPE) } }

private val style get() = imageCreated.callee().parameterTypes[3]

private fun styleCall(label: String, valueType: () -> String) =
    reelsShareIcon.point(label) { invokeStatic { params(style, valueType()); returns(style) } }

internal val widthSet = styleCall("widthSet") { Type.Long }

private val heightSet = widthSet.next { invokeStatic { params(style, Type.Long); returns(style) } }

private val labelSet = styleCall("labelSet") { Type.CharSequence }

private val keySet = styleCall("keySet") { Type.Object }

private val focusableSet = styleCall("focusableSet") { Type.Boolean }

private val alignSet = focusableSet.next { invokeStatic { paramCount(2); hasParam(style); returns(style) } }

private val roleSet = alignSet.next { invokeStatic { params(style, Type.String); returns(style) } }

private val clickSet = styleCall("clickSet") { FUNCTION1 }

private val centered = alignSet.writer(1).field("centered")

private val emptyStyle = widthSet.previous { opcode(Opcode.SGET_OBJECT) }.field("emptyStyle")

// The margin has no call of its own: it is an item joined to the style.
private val marginEdge = heightSet.next { opcode(Opcode.SGET_OBJECT) }.field("marginEdge")

private val marginCreated = heightSet.next { invokeDirect { params(marginEdge.ref.fieldType, Type.Long) } }

private val marginJoined = heightSet.next { invokeDirect { owner(style); name("<init>"); paramCount(2) } }

/**
 * The style of a square button, as the Reels share button sets it. [size] and [margin] are encoded
 * Litho dimensions, [click] is an Instagram `Function1`.
 */
internal fun CodeScope.lithoButtonStyle(
    size: ValueRef,
    label: ValueRef,
    key: ValueRef,
    click: ValueRef,
    margin: ValueRef? = null,
): ValueRef {
    fun ValueRef.with(setter: PointTarget, value: ValueRef) = this@lithoButtonStyle.call(setter.callee(), this, value)
    fun ValueRef.withMargin(value: ValueRef) = create(marginJoined, this, create(marginCreated, staticField(marginEdge), value))
    val sized = staticField(emptyStyle).with(widthSet, size).with(heightSet, size)
    return (if (margin == null) sized else sized.withMargin(margin))
        .with(labelSet, label)
        .with(keySet, key)
        .with(focusableSet, bool(true))
        .with(alignSet, staticField(centered))
        .with(roleSet, string("android.widget.Button"))
        .with(clickSet, click.cast(FUNCTION1))
}

internal fun CodeScope.lithoImageButton(drawable: ValueRef, buttonStyle: ValueRef): ValueRef =
    create(imageCreated, nullObject, drawable, enumValue(SCALE_TYPE, "FIT_CENTER"), buttonStyle, bool(false), bool(false), bool(false))

private fun CodeScope.create(constructor: PointTarget, vararg arguments: ValueRef): ValueRef =
    constructor.callee().let { newInstance(it.owner, it.proto, *arguments) }
