// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.youtube.misc.bindings.DragHandle
import app.reseam.youtube.misc.bindings.RowDragging
import app.reseam.youtube.misc.bindings.RowDrags

/** Lets extensions drag rows of the lists the user can reorder. */
val rowDraggingHook = patch {
    compatibleWith(YOUTUBE)

    execute {
        helper.classDef.addInterface(RowDragging.descriptor)
        helper.addMethod("patch_canDrag", "(Landroid/view/View;)Z") {
            val list = thisObject.field(helperList)
            returnValue(thisObject.field(helperCallback).call(canDrag, list, list.call(holderOfRow, param(0))))
        }
        helper.addMethod("patch_drag", "(Landroid/view/View;)V") {
            thisObject.call(startDrag, thisObject.field(helperList).call(holderOfRow, param(0)))
            returnVoid()
        }
        helper.addMethod("patch_dropOn", "(Landroid/view/View;Landroid/view/View;)V") {
            val list = thisObject.field(helperList)
            thisObject.field(helperCallback).call(movedOver, list, list.call(holderOfRow, param(0)), list.call(holderOfRow, param(1)))
            thisObject.call(select, nullObject, int(0))
            returnVoid()
        }

        handle.classDef.addInterface(DragHandle.descriptor)
        handle.addMethod("patch_drag", "(Landroid/view/View;)V") {
            thisObject.call(handleTouched, param(0), nullObject)
            returnVoid()
        }
        val handleId = resources.id("drag_handle")
        handleBound.captureArgumentAs("properties", 0).captureArgumentAs("touched", 1).after {
            capture("properties").call(setViewTag, int(handleId.toInt()), capture("touched"))
        }

        // A closed page takes its helper off the list by attaching it to none.
        listAttached.after { whenNotNull(param(0)) { RowDrags.attached(param(0), thisObject.field(listHelper)) } }
        val pressedHelper = rowLongPressed.reserveLocal("pressedHelper", helper.descriptor)
        val pressedRow = rowLongPressed.reserveLocal("pressedRow", Type.View)
        rowLongPressed.before { local(pressedHelper).assign(thisObject.field(longPressHelper)) }
        rowPressed.captureArgumentAs("row", 1).before { local(pressedRow).assign(capture("row")) }
        longPressAccepted.before { RowDrags.held(local(pressedHelper), local(pressedHelper).field(helperList), local(pressedRow)) }
    }
}

private val startDrag = method("start drag") {
    strings("Start drag has been called but dragging is not enabled")
    paramCount(1)
    returns(Type.Void)
}

private val helper = classTarget("item touch helper") {
    bytecode.findClass(startDrag.owner) ?: error("The item touch helper class is missing")
}

private val helperList = startDrag.point("dragged list") { opcode(Opcode.IGET_OBJECT); field { type(RECYCLER_VIEW) } }.field()

private val canDrag = startDrag.point("drag allowed") { invokeVirtual { hasParam(RECYCLER_VIEW); returns(Type.Boolean) } }.callee()

private val dragCallback = classTarget("drag callback") {
    bytecode.findClass(canDrag.owner) ?: error("The drag callback class is missing")
}

private val helperCallback = startDrag.point("helper callback") { opcode(Opcode.IGET_OBJECT); field { type(dragCallback.descriptor) } }.field()

private val select = method("select dragged row") {
    inClass(helper)
    strings("Must pass a ViewHolder when dragging")
}

private val movedOver = method("row moved over another") {
    inClass(dragCallback)
    flags(AccessFlags.ABSTRACT)
    paramCount(3)
    param(0, RECYCLER_VIEW)
    returns(Type.Boolean)
}

private val rowLongPressed = method("row long press") {
    name("onLongPress")
    calls(canDrag)
}

private val longPressHelper = rowLongPressed.point("helper") { opcode(Opcode.IGET_OBJECT); field { type(helper.descriptor) } }.field()

private val rowPressed = rowLongPressed.point("pressed row") { invokeVirtual { owner(RECYCLER_VIEW); params(Type.View) } }

private val holderOfRow = rowPressed.callee()

// Asks the callback whether a long press drags, which YouTube's never do.
private val longPressAccepted = rowLongPressed.point("long press accepted") { invokeVirtual { owner(dragCallback.descriptor); params() } }

// The rows YouTube draws as views of their own kind.
private val dragCoordinator = klass("drag coordinator") {
    strings("DragReorderCoordinator.DATA_ADAPTER_KEY")
    hasInstanceField(RECYCLER_VIEW)
}

private val listAttached = method("reorderable list attached") {
    inClass(dragCoordinator)
    param(0, RECYCLER_VIEW)
    returns(Type.Void)
}

private val listHelper = listAttached.point("list helper") { opcode(Opcode.IGET_OBJECT); field { type(helper.descriptor) } }.field()

private val dragByHandle = method("drag by handle") {
    custom { !isStatic }
    param(0, Type.View)
    paramCount(3)
    calls(startDrag)
}

private val handleTouched = method("drag handle touched") {
    calls(dragByHandle)
    returns(Type.Void)
}

private val handle = classTarget("drag handle") {
    bytecode.findClass(handleTouched.owner) ?: error("The drag handle class is missing")
}

private val handleBound = method("drag handle properties") { calls(handle.method("<init>")) }
    .point("drag handle made") { invokeDirect { owner(handle.descriptor) } }
    .next { invoke { returns(Type.Void) } }

private val handleProperties = classTarget("properties of the drag handle") {
    bytecode.findClass(handleBound.callee().owner) ?: error("The component properties class is missing")
}

private val setViewTag = method("set view tag") {
    inClass(handleProperties)
    params(Type.Int, Type.Object)
    returns(Type.Void)
}
