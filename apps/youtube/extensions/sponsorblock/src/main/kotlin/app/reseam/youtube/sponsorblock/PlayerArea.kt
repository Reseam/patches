// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.graphics.Point
import android.graphics.Rect
import android.view.View
import app.reseam.bundle.identifier
import app.reseam.youtube.controls.PlayerControls
import app.reseam.youtube.core.dp
import app.reseam.youtube.player.PlayerType

internal class PlayerArea(private val overlay: View) {
    private val safeArea = id("inset_overlay_view_layout")
    private val fullscreenButton = id("fullscreen_button")
    private val captions = id("subtitle_window_identifier")
    private val margin = dp(12f)

    fun freeCorner(width: Int): Point {
        val area = clearOfCutouts()
        val right = area.right - margin
        val buttons = boundsOf(fullscreenButton).takeIf { PlayerControls.isVisible }
        val captions = boundsOf(captions)?.takeIf { it.right > right - width }
        val top = listOfNotNull(buttons, captions).filter { it.centerY() > area.centerY() }.minOfOrNull { it.top }
        return Point(right, if (top == null) area.bottom - margin else top - margin / 2)
    }

    val panelTop: Int
        get() = margin + if (PlayerType.current == PlayerType.WATCH_WHILE_FULLSCREEN) clearOfCutouts().top else boundsOf(overlay).bottom

    val bounds: Rect
        get() = boundsOf(overlay)

    private fun clearOfCutouts() = boundsOf(safeArea) ?: bounds

    private fun id(name: String) = overlay.context.identifier(name, "id")

    private fun boundsOf(id: Int): Rect? =
        overlay.rootView.findViewById<View>(id)?.takeIf { it.isShown && it.width > 0 }?.let(::boundsOf)
}

private fun boundsOf(view: View): Rect {
    val (x, y) = IntArray(2).also(view::getLocationOnScreen)
    return Rect(x, y, x + view.width, y + view.height)
}
