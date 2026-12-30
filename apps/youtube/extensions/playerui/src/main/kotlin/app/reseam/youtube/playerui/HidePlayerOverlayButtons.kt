// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("HidePlayerOverlayButtons")

package app.reseam.youtube.playerui

import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.widget.ImageView
import android.widget.RelativeLayout
import app.reseam.bundle.Logger
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.PlayerOverlaySettings

@Export(name = "castVisibility")
fun getCastButtonOverrideV2(original: Int): Int {
    val hide = PlayerOverlaySettings.hideCastButton.value
    Logger.debug { "HidePlayerOverlayButtons.castVisibility: $hide" }
    return if (hide) View.GONE else original
}

@Export(name = "castEnabled")
fun getCastButtonOverrideV2(original: Boolean): Boolean {
    val hide = PlayerOverlaySettings.hideCastButton.value
    Logger.debug { "HidePlayerOverlayButtons.castEnabled: $hide" }
    return !hide && original
}

@Export
fun hideCaptionsButton(button: ImageView?) {
    val hide = PlayerOverlaySettings.hideCaptionsButton.value
    Logger.debug { "HidePlayerOverlayButtons.captions: $hide" }
    if (hide && button != null) button.visibility = View.GONE
}

@Export
fun hideCollapseButton(button: ImageView?) {
    val hide = PlayerOverlaySettings.hideCollapseButton.value
    Logger.debug { "HidePlayerOverlayButtons.collapse: $hide" }
    if (!hide || button == null) return
    button.setImageResource(android.R.color.transparent)
    button.imageAlpha = 0
    button.isEnabled = false
    (button.layoutParams as? RelativeLayout.LayoutParams)?.apply {
        width = 0
        height = 0
    }
}

@Export
fun setTitleAnchorStartMargin(view: View?) {
    val hide = PlayerOverlaySettings.hideCollapseButton.value
    Logger.debug { "HidePlayerOverlayButtons.titleAnchor: $hide" }
    if (!hide || view == null) return
    (view.layoutParams as? RelativeLayout.LayoutParams)?.marginStart = 0
}

@Export
fun hidePreviousNextButtons(parent: View?) {
    val hide = PlayerOverlaySettings.hidePlayerPreviousNextButtons.value
    Logger.debug { "HidePlayerOverlayButtons.previousNext: $hide" }
    if (!hide || parent == null) return
    parent.post {
        listOf("player_control_previous_button_touch_area", "player_control_next_button_touch_area")
            .map { parent.context.identifier(it, "id") }
            .forEach { remove(parent, it) }
    }
}

private fun remove(parent: View, id: Int) {
    if (id == 0) return
    val view = parent.findViewById<View>(id) ?: return
    val group = view.parent as? ViewGroup
    if (group != null) group.removeView(view) else view.visibility = View.GONE
}

/** YouTube sets up the time bar together with this button, so a hidden one is replaced by a button that is on no screen. */
@Export
fun fullscreenButton(button: View?): View? {
    val hide = PlayerOverlaySettings.hideFullscreenButton.value
    Logger.debug { "HidePlayerOverlayButtons.fullscreen: $hide" }
    if (!hide || button == null) return button
    val standIn = ImageView(button.context).apply { layoutParams = ViewGroup.MarginLayoutParams(button.layoutParams) }
    // The other buttons in the row take their place and height from it.
    button.visibility = View.INVISIBLE
    button.layoutParams.width = 1
    return standIn
}

@Export
fun inflatePlayerControlButtons(stub: ViewStub): View =
    stub.inflate().also { hidePlayerControlButtonsBackground(it) }

@Export
fun hidePlayerControlButtonsBackground(root: View) {
    if (PlayerOverlaySettings.hidePlayerControlButtonsBackground.value) hideBackgrounds(root)
}

@Export
fun hideButtonCircle(circle: Drawable) {
    if (PlayerOverlaySettings.hidePlayerControlButtonsBackground.value) circle.hide()
}

private fun hideBackgrounds(view: View) {
    view.background?.hide()
    if (view is ViewGroup) (0 until view.childCount).forEach { hideBackgrounds(view.getChildAt(it)) }
}

// Backgrounds position the icons with their padding, so they stay in place.
private fun Drawable.hide() {
    mutate().alpha = 0
}
