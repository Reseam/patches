// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.miniplayer

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import app.reseam.bundle.identifier

internal fun videoWidth(barHeight: Int) = barHeight * 16 / 9

internal fun View.navigationTop(): Int? {
    val navigation = rootView.findByName("bottom_bar_container")?.takeIf { it.isShown && it.height > 0 } ?: return null
    val location = IntArray(2)
    navigation.getLocationInWindow(location)
    val navigationTop = location[1]
    getLocationInWindow(location)
    return navigationTop - location[1]
}

internal val View.isLandscape: Boolean
    get() = width > height

internal fun Context.dimension(name: String) = resources.getDimensionPixelSize(identifier(name, "dimen"))

internal val MotionEvent.isLast: Boolean
    get() = actionMasked == MotionEvent.ACTION_UP || actionMasked == MotionEvent.ACTION_CANCEL

internal fun View.findByName(name: String): View? = findViewById(context.identifier(name, "id"))

internal fun View.find(name: String): View = findByName(name) ?: error("Missing miniplayer view: $name")

internal fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
