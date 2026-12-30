// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.instants

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import app.reseam.bundle.dpToPx
import app.reseam.bundle.statusBarHeight

private const val INSTAGRAM_HEADER_DP = 56

/** A button over the Instants screen, whose own controls are drawn by Compose, and the [content] it acts on. */
class InstantsButton<T : Any>(private val show: TextView.(content: T?, onCamera: Boolean) -> Unit) {
    private var button: TextView? = null
    private var onCamera = false

    var screen: Any? = null
        private set

    var content: T? = null
        set(value) {
            field = value
            update()
        }

    fun attach(screen: Any, root: View, page: Enum<*>, setUp: TextView.() -> Unit) {
        detach(this.screen)
        this.screen = screen
        showPage(page)
        root.post {
            if (screen !== this.screen || !root.isAttachedToWindow) return@post
            button = overlayButton(root)?.apply(setUp)
            update()
        }
    }

    fun showPage(page: Enum<*>) {
        onCamera = page.name == "CAMERA"
        update()
    }

    fun detach(screen: Any?) {
        if (screen !== this.screen) return
        (button?.parent as? ViewGroup)?.removeView(button)
        button = null
        this.screen = null
        content = null
    }

    private fun update() {
        button?.run { post { show(content, onCamera) } }
    }
}

private fun overlayButton(root: View): TextView? {
    val parent = root.rootView.findViewById<View>(android.R.id.content) as? FrameLayout ?: return null
    val resources = root.resources
    val button =
        TextView(root.context).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            val horizontal = resources.dpToPx(12)
            val vertical = resources.dpToPx(8)
            setPadding(horizontal, vertical, horizontal, vertical)
            background =
                GradientDrawable().apply {
                    setColor(0xCC202020.toInt())
                    cornerRadius = resources.dpToPx(20).toFloat()
                }
            elevation = resources.dpToPx(8).toFloat()
        }
    val params =
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
            val margin = resources.dpToPx(12)
            setMargins(margin, root.statusBarHeight() + resources.dpToPx(INSTAGRAM_HEADER_DP), margin, 0)
        }
    parent.addView(button, params)
    return button
}
