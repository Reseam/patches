// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.view.View

private const val MOVE_DURATION = 150L

/** Keeps [button] in the free lower right corner of [area]. It slides there while it shows, and appears in place. */
internal class CornerPlacement(private val button: View, private val area: PlayerArea) {
    private var wasShown = false
    private var rise = 0f

    fun update() {
        val shows = button.visibility == View.VISIBLE
        if (shows) place(animated = wasShown)
        wasShown = shows
    }

    private fun place(animated: Boolean) {
        val corner = area.freeCorner(button.width)
        val player = area.bounds
        button.translationX = (corner.x - player.right).toFloat()
        val newRise = (corner.y - player.bottom).toFloat()
        if (newRise == rise) return
        rise = newRise
        button.animate().translationY(rise).setDuration(if (animated) MOVE_DURATION else 0).start()
    }
}
