// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.controls

import android.app.Activity
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import app.reseam.youtube.core.dp
import java.lang.ref.WeakReference

private const val SHOWN_MILLIS = 10_000L
private const val FADE_MILLIS = 150L
private const val BOTTOM_BAR = 64f

private var shown = WeakReference<View>(null)

/** Offers [action] on what [message] says was done, above the bottom bar of [activity]. */
fun showSnackbar(activity: Activity, message: String, action: String, onAction: () -> Unit) {
    shown.get()?.remove()
    val surface = foregroundColor(activity)
    val content = dialogBackgroundColor(activity)
    val bar = LinearLayout(activity)
    bar.apply {
        gravity = Gravity.CENTER_VERTICAL
        background = roundedBackground(surface, 8f)
        elevation = dp(6f).toFloat()
        setPadding(dp(16f), 0, dp(4f), 0)
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        addView(sheetText(activity, message, 14f).apply { setTextColor(content) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(
            textButton(activity, content, surface) {
                bar.remove()
                onAction()
            }.apply {
                text = action
                typeface = Typeface.DEFAULT_BOLD
            },
            LinearLayout.LayoutParams(WRAP_CONTENT, dp(48f)),
        )
        alpha = 0f
        animate().alpha(1f).setDuration(FADE_MILLIS).start()
        postDelayed({ remove() }, SHOWN_MILLIS)
    }
    val window = activity.window.decorView as ViewGroup
    val clearOfBottomBar = activity.findViewById<View>(android.R.id.content).rootWindowInsets.systemWindowInsetBottom + dp(BOTTOM_BAR)
    window.addView(bar, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM).apply { setMargins(dp(12f), 0, dp(12f), clearOfBottomBar) })
    shown = WeakReference(bar)
}

private fun View.remove() {
    (parent as? ViewGroup)?.removeView(this)
}
