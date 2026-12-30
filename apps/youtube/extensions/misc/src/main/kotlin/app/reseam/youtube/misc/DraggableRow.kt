// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.misc

import android.view.View
import android.view.ViewGroup
import app.reseam.bundle.identifier

/** A row the user can reorder. Its [handle] is null when it is a view of its own kind, which [helper] drags by itself. */
internal class DraggableRow private constructor(private val list: ViewGroup, private val row: View, val helper: RowDragging, private val handle: View?) {
    fun drag() {
        if (handle == null) helper.patch_drag(row) else handle.dragHandle?.patch_drag(handle)
    }

    /** Swaps the row with the next one in [direction], down when positive. */
    fun move(direction: Int) {
        if (neighbour(direction) == null) list.scrollBy(0, direction * row.height)
        val neighbour = neighbour(direction) ?: return
        drag()
        helper.patch_dropOn(row, neighbour)
    }

    private fun neighbour(direction: Int): View? =
        list.children.filter { (it.top - row.top) * direction > 0 }.minByOrNull { (it.top - row.top) * direction }?.takeIf { of(list, it) != null }

    companion object {
        fun around(view: View): DraggableRow? =
            generateSequence(view) { it.parent as? View }.zipWithNext().firstNotNullOfOrNull { (row, list) -> of(list, row) }

        fun of(list: View, row: View): DraggableRow? {
            if (list !is ViewGroup) return null
            val handle = row.withDescendants.firstOrNull { it.dragHandle != null }
            // YouTube keeps the helper of a list of elements on the list itself.
            val helper = list.getTag(if (handle == null) list.dragHandleId else list.context.identifier("elements_item_touch_helper", "id"))
            return (helper as? RowDragging)?.takeIf { handle != null || it.patch_canDrag(row) }?.let { DraggableRow(list, row, it, handle) }
        }
    }
}

private val View.dragHandle: DragHandle?
    get() = getTag(dragHandleId) as? DragHandle

private val ViewGroup.children: Sequence<View>
    get() = (0 until childCount).asSequence().map(::getChildAt)

private val View.withDescendants: Sequence<View>
    get() = sequenceOf(this) + ((this as? ViewGroup)?.children?.flatMap { it.withDescendants } ?: emptySequence())
