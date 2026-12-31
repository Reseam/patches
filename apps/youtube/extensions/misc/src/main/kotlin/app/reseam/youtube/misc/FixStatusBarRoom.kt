// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FixStatusBarRoom")
@file:Suppress("DEPRECATION")

package app.reseam.youtube.misc

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.WindowInsets
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext

@Export
fun fitInsets(activity: Activity) {
    val root = activity.window.decorView
    root.setOnApplyWindowInsetsListener { view, insets -> view.onApplyWindowInsets(insets.overWindowOf(view)) }
    var top = 0
    root.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
        if (view.windowTop == top) return@addOnLayoutChangeListener
        top = view.windowTop
        view.requestApplyInsets()
    }
}

@Export
fun rootInsets(view: View): WindowInsets? = view.rootWindowInsets?.overWindowOf(view)

private fun WindowInsets.overWindowOf(view: View): WindowInsets {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return this
    // In multi-window mode the insets also hold the window's own title bar.
    if (YouTubeContext.mainActivity?.isInMultiWindowMode != false) return this
    return inset(0, view.windowTop.coerceIn(0, systemWindowInsetTop), 0, 0)
}

private val View.windowTop: Int
    get() = IntArray(2).also(rootView::getLocationOnScreen)[1]
