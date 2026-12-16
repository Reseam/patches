// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("TextSelection")

package app.reseam.redreader.selection

import android.view.View
import android.widget.TextView
import app.reseam.runtime.Export

/**
 * Selectable text takes taps for itself, and its first tap only for focus. Taps go to the post or comment around it
 * instead, and the text takes focus from the long press that selects until the selection ends.
 */
@Export
fun allow(view: TextView) {
    view.setTextIsSelectable(true)
    view.isFocusableInTouchMode = false
    view.setOnClickListener { text -> itemAround(text)?.performClick() }
    view.setOnLongClickListener { text ->
        text.isFocusableInTouchMode = true
        false
    }
    view.setOnFocusChangeListener { text, focused -> if (!focused) text.isFocusableInTouchMode = false }
}

private fun itemAround(view: View): View? =
    generateSequence(view.parent as? View) { it.parent as? View }.firstOrNull(View::hasOnClickListeners)
