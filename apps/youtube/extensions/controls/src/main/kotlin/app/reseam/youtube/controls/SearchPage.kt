// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.controls

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import app.reseam.bundle.ReseamPatches
import app.reseam.runtime.ui.ListItem

private const val EDGE_DP = 16f
private const val GAP_DP = 4f
private const val OUTER_RADIUS_DP = 16f
private const val INNER_RADIUS_DP = 8f

/** A page of rows in the look of the settings. The runtime's list screen filters rows it already has, this one shows what a search finds. */
class SearchPage(activity: Activity, title: String, hint: String, onQuery: (String) -> Unit) {
    val ui = ReseamPatches.bundle().ui(activity)
    private val rows = Rows(activity)
    private val dialog = Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar)

    init {
        val edge = ui.px(EDGE_DP)
        val field = ui.searchBar(hint).apply { onQueryChange { onQuery(it.trim()) } }
        val list = ListView(activity).apply {
            setPadding(edge, 0, edge, edge)
            clipToPadding = false
            divider = ColorDrawable(Color.TRANSPARENT)
            dividerHeight = ui.px(GAP_DP)
            selector = ColorDrawable(Color.TRANSPARENT)
            itemsCanFocus = true
            adapter = rows
        }
        dialog.setContentView(
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                fitsSystemWindows = true
                setBackgroundColor(ui.colors.surface)
                addView(ui.topBar(title) { dialog.dismiss() }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(field, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(edge, 0, edge, 0) })
                addView(list, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            }
        )
    }

    fun show() = dialog.show()

    fun clear() = rows.clear()

    /** [row] makes the row of an entry each time it comes on screen, so a section can hold thousands. */
    fun <T> section(label: String, entries: List<T>, row: (T) -> ListItem) {
        if (entries.isEmpty()) return
        message(label)
        rows.addAll(entries.mapIndexed { index, entry -> { row(entry).rounded(first = index == 0, last = index == entries.lastIndex) } })
    }

    fun message(text: String) = rows.add { ui.sectionLabel(text) }

    // The rows of a section look like one block.
    private fun ListItem.rounded(first: Boolean, last: Boolean) = apply {
        val top = if (first) OUTER_RADIUS_DP else INNER_RADIUS_DP
        val bottom = if (last) OUTER_RADIUS_DP else INNER_RADIUS_DP
        background = ui.ripple(ui.shape(ui.colors.surfaceContainer, top, bottom), top, bottom, ui.colors.onSurface)
    }

    private class Rows(context: Context) : ArrayAdapter<() -> View>(context, 0) {
        override fun areAllItemsEnabled() = false

        override fun isEnabled(position: Int) = false

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View = checkNotNull(getItem(position)).invoke()
    }
}
