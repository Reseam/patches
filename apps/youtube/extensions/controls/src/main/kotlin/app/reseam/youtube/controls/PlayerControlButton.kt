// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.controls

import android.graphics.Typeface
import android.graphics.drawable.AnimatedVectorDrawable
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import app.reseam.bundle.Logger
import app.reseam.bundle.identifier
import app.reseam.bundle.isMainThread
import java.lang.ref.WeakReference

/** Null when the patch did not add the control's views, which is logged. */
fun playerControlButton(
    root: View,
    buttonId: String,
    containerId: String = buttonId,
    textId: String? = null,
    description: CharSequence? = null,
    enabled: () -> Boolean,
    longClick: ((View) -> Unit)? = null,
    click: (View) -> Unit,
): PlayerControlButton? = runCatching {
    PlayerControlButton(root, buttonId, containerId, textId, description, enabled, longClick, click)
}
    .onFailure { Logger.error(it) { "Player control $buttonId failed to initialize" } }
    .getOrNull()

private const val LARGE_TEXT_SIZE_DP = 15f

class PlayerControlButton
internal constructor(
    root: View,
    buttonId: String,
    containerId: String,
    textId: String?,
    description: CharSequence?,
    private val enabled: () -> Boolean,
    longClick: ((View) -> Unit)?,
    click: (View) -> Unit,
) {
    private val container = WeakReference(root.find(containerId))
    private val button = WeakReference(root.find(buttonId))
    private val textOverlay = WeakReference(textId?.let { root.find(it) as TextView })

    internal val alignmentView: View?
        get() = button.get()

    internal val rowView: View?
        get() = container.get()

    init {
        container.get()?.visibility = View.GONE
        button.get()?.run {
            isActivated = PlayerControls.isBold
            if (description != null) contentDescription = description
            setOnClickListener {
                animateIcon()
                click(it)
            }
            if (longClick != null)
                setOnLongClickListener {
                    animateIcon()
                    longClick(it)
                    true
                }
        }
        PlayerControls.register(this)
    }

    private fun animateIcon() {
        ((button.get() as? ImageView)?.drawable?.current as? AnimatedVectorDrawable)?.start()
    }

    fun setVisibility(shouldShow: Boolean) {
        val view = container.get() ?: return
        view.animate().cancel()
        if (shouldShow && enabled()) {
            view.visibility = View.VISIBLE
            view.alpha = 1f
        } else view.visibility = View.GONE
    }

    fun setIcon(resourceId: Int) {
        (button.get() as? ImageView)?.setImageResource(resourceId)
    }

    /** Tells accessibility services that what the button switches is on. */
    fun setSelected(selected: Boolean) {
        button.get()?.isSelected = selected
    }

    fun setTextOverlay(text: CharSequence?) {
        val view = textOverlay.get() ?: return
        if (isMainThread()) view.text = text else view.post { view.text = text }
    }

    /** Shows [text] in place of the icon that frames it; without text the icon stays. Main thread only. */
    fun setLargeText(text: CharSequence) {
        (button.get() as? ImageView)?.imageAlpha = if (text.isEmpty()) 255 else 0
        textOverlay.get()?.run {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, LARGE_TEXT_SIZE_DP)
            setTypeface(typeface, Typeface.BOLD)
        }
    }
}

private fun View.find(name: String): View {
    val id = context.identifier(name, "id")
    check(id != 0) { "Missing player control resource: $name" }
    return findViewById(id) ?: error("Missing player control view: $name")
}
