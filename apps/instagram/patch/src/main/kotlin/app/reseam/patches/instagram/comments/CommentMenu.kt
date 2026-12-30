// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.comments

import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.instagram.core.FUNCTION0
import app.reseam.patches.instagram.core.resourceId

internal const val COMMENT_REPOSITORY = "com.instagram.comments.mvvm.data.MediaCommentListRepository"

internal class MenuAction(val icon: Int, val label: Int)

/** The action Instagram pairs with [drawable]. Its label comes from there because strings live in Instagram's string packs. */
internal fun PatchRuntime.menuAction(drawable: String): MenuAction {
    val icon = resourceId("drawable", drawable)
    val label = method(drawable) { name("<init>"); paramCount(0); literals(icon) }
        .point { literal(icon) }
        .next { opcode(Opcode.CONST) }.instruction.literal!!
    return MenuAction(icon.toInt(), label.toInt())
}

private val commentMenuBuilder = method("commentMenuBuilder") {
    accesses { type(COMMENT_REPOSITORY) }
    returns(Type.List)
    paramCount(6)
    param(2, Type.String)
    param(3, Type.String)
    param(4, Type.Boolean)
    param(5, Type.Boolean)
}

private val commentLookup = commentMenuBuilder.point { invokeStatic { paramCount(3); hasParam(Type.String) } }

internal val commentModel get() = commentLookup.instruction.methodRef!!.returnType

private val shownComment = commentLookup.next { resultOf() }.captureAs("comment")

/** Where the long-press menu of the captured "comment" has no items yet. */
internal val commentMenu = shownComment.next { invokeDirect { owner(Type.ArrayList); name("<init>") } }
    .next { invokeDirect { owner(Type.ArrayList); name("<init>") } }
    .captureArgumentAs("items", 0)

// The builder turns each action into a (style, icon, label, click) item. Searching from that loop skips items other patches added.
private val firstItem = commentMenuBuilder.point { invokeInterface { owner("java.util.Iterator"); name("next") } }
    .next { invokeDirect { name("<init>"); paramCount(4); hasParam(FUNCTION0) } }

private val firstItemStyle = firstItem.previous { opcode(Opcode.SGET_OBJECT) }.field("firstItemStyle")

/** Adds an item at [commentMenu]. [click] is an Instagram `Function0`. */
internal fun CodeScope.addCommentMenuItem(action: MenuAction, click: ValueRef) {
    val parameterTypes = firstItem.instruction.methodRef!!.parameterTypes
    val item = newInstance(
        firstItem.previous { opcode(Opcode.NEW_INSTANCE) }.instruction.typeRef!!,
        "(${parameterTypes.joinToString("")})V",
        staticField(firstItemStyle),
        newInstance(parameterTypes[1], "(I)V", int(action.icon)),
        newInstance(parameterTypes[2], "(I)V", int(action.label)),
        click.cast(FUNCTION0),
    )
    capture("items").callVirtual(Type.ArrayList, "add", "(${Type.Object})Z", item)
}
