// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("TimelineScrollbar")

package app.reseam.x.timeline

import android.content.res.Resources
import android.view.MotionEvent
import android.view.View
import app.reseam.runtime.Export
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import kotlin.math.max
import kotlin.math.roundToInt

private const val THUMB_MIN_DP = 48f
private const val TOUCH_WIDTH_DP = 20f

private val modifiers = WeakHashMap<Any, Any>()

private var gripFromThumbTop: Float? = null

@Export external fun newTouchModifier(list: WeakReference<Any>): Any

/** Makes a touch modifier keep the current gesture. Compose lets go of it again after each one. */
@Export external fun keepGesture(modifier: Any)

@Export external fun layout(list: Any): Any

@Export external fun rowCount(layout: Any): Int

@Export external fun shownRows(layout: Any): List<Any>

@Export external fun rowIndex(row: Any): Int

@Export external fun width(layout: Any): Int

@Export external fun height(layout: Any): Int

@Export external fun scrollTo(list: Any, row: Int)

@Export
fun fits(layout: Any): Boolean = shownRows(layout).size >= rowCount(layout)

@Export
fun touchModifier(list: Any): Any = modifiers.getOrPut(list) { newTouchModifier(WeakReference(list)) }

@Export
fun onTouch(reference: WeakReference<Any>, event: MotionEvent): Boolean {
    val list = reference.get() ?: return false
    val layout = layout(list)
    if (fits(layout)) return false
    val thumb = Thumb(layout)
    when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            gripFromThumbTop = (event.y - thumb.top).takeIf { thumb.isTouchedBy(event) }
            if (gripFromThumbTop != null) keepGesture(touchModifier(list))
        }
        MotionEvent.ACTION_MOVE -> gripFromThumbTop?.let { scrollTo(list, thumb.rowAt(event.y - it)) }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> gripFromThumbTop = null
    }
    return gripFromThumbTop != null
}

/** The thumb where X draws it. */
private class Thumb(layout: Any) {
    private val width = width(layout)
    private val height = height(layout)
    private val rows = rowCount(layout)
    private val first = rowIndex(shownRows(layout).first())
    private val visible = rowIndex(shownRows(layout).last()) - first + 1
    private val density = Resources.getSystem().displayMetrics.density
    private val hiddenRows = max(rows - visible, 1)
    private val length = max(height * visible / rows.toFloat(), THUMB_MIN_DP * density).coerceAtMost(height.toFloat())
    private val travel = max(height - length, 1f)

    val top = travel * (first / hiddenRows.toFloat()).coerceIn(0f, 1f)

    fun rowAt(top: Float): Int = (hiddenRows * (top / travel).coerceIn(0f, 1f)).roundToInt()

    fun isTouchedBy(event: MotionEvent): Boolean {
        val fromEdge = if (Resources.getSystem().configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) event.x else width - event.x
        return fromEdge <= TOUCH_WIDTH_DP * density && event.y in top..top + length
    }
}
