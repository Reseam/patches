// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NavigationLabels")

package app.reseam.tiktok.navigation

import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import app.reseam.runtime.Export

/** Hides a tab's [label] and centers its icons, which TikTok pins above the label. */
@Export
fun hide(label: TextView) {
    label.visibility = View.GONE
    label.addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                view.removeOnAttachStateChangeListener(this)
                val tab = view.parent as ViewGroup
                tab.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> center(tab) }
            }

            override fun onViewDetachedFromWindow(view: View) {}
        }
    )
}

private fun center(tab: ViewGroup) {
    val icons =
        (0 until tab.childCount).map(tab::getChildAt).filter {
            it is ImageView && it.visibility == View.VISIBLE
        }
    if (icons.isEmpty()) return
    val middle = (icons.minOf { it.top } + icons.maxOf { it.bottom }) / 2
    val top = (tab.paddingTop + tab.height / 2 - middle).coerceAtLeast(0)
    if (top == tab.paddingTop) return
    tab.post { tab.setPadding(tab.paddingLeft, top, tab.paddingRight, tab.paddingBottom) }
}
