// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RowDrags")

package app.reseam.youtube.misc

import android.view.HapticFeedbackConstants
import android.view.View
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import app.reseam.youtube.settings.FeedSettings

/** androidx's ItemTouchHelper, for the rows of the list it is attached to. */
@Export
interface RowDragging {
    @Export fun patch_canDrag(row: View): Boolean

    @Export fun patch_drag(row: View)

    /** Ends the drag of [row] in the place of [neighbour]. */
    @Export fun patch_dropOn(row: View, neighbour: View)
}

/** What touching a handle that is an element does. It brings the command that saves the row's new place. */
@Export
interface DragHandle {
    @Export fun patch_drag(handle: View)
}

internal val View.dragHandleId: Int
    get() = context.identifier("drag_handle", "id")

@Export fun attached(list: View, helper: RowDragging) = list.setTag(list.dragHandleId, helper)

@Export
fun held(helper: RowDragging, list: View, row: View) {
    if (!FeedSettings.holdToReorder.value) return
    val draggable = DraggableRow.of(list, row)?.takeIf { it.helper === helper } ?: return
    row.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    // The row notices the long press too and would open its menu.
    cancelTouch(row::dispatchTouchEvent)
    draggable.drag()
}
