// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("NavigationLabels")

package app.reseam.tiktok.navigation

import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import app.reseam.runtime.Export

/**
 * Hides a navigation bar [label]. The icons stay pinned to the top of the tab, above where the
 * label was, so once the tab is shown its content moves down to the middle.
 */
@Export
fun hide(label: TextView) {
    label.visibility = View.GONE
    label.addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                view.removeOnAttachStateChangeListener(this)
                val tab = view.parent as? ViewGroup ?: return
                tab.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> center(tab) }
                center(tab)
            }

            override fun onViewDetachedFromWindow(view: View) {}
        }
    )
}

// Pads the top of the tab so its visible icons sit in the middle. Badges keep their place on the
// icons because the whole content moves.
private fun center(tab: ViewGroup) {
    val icons = (0 until tab.childCount).map(tab::getChildAt).filter {
        it is ImageView && it.visibility == View.VISIBLE
    }
    if (icons.isEmpty() || tab.height == 0) return

    val iconsMiddle = (icons.minOf { it.top } + icons.maxOf { it.bottom }) / 2

    val paddingTop = (tab.paddingTop + tab.height / 2 - iconsMiddle).coerceAtLeast(0)
    if (paddingTop == tab.paddingTop) return

    tab.post { tab.setPadding(tab.paddingLeft, paddingTop, tab.paddingRight, tab.paddingBottom) }
}
