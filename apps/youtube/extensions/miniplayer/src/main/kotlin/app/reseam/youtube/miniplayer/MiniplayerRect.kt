// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MiniplayerRect")

package app.reseam.youtube.miniplayer

import android.graphics.Rect
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.settings.PlayerSettings
import java.lang.ref.WeakReference

private var lastSizing = WeakReference<Any>(null)
private val requestedRect = Rect()

/** Where YouTube animates the player to on minimize, and from on expand. */
@Export
fun place(sizing: Any, rect: Rect): Rect {
    lastSizing = WeakReference(sizing)
    requestedRect.set(rect)
    val placed = if (PlayerSettings.compactMiniplayer.value) barRect(rect) else rect
    return if (closesOnMinimize) placed.belowScreen() else placed
}

/** Whether YouTube uses its newer miniplayer, which has a size and place of its own and never asks for ours. */
@Export
fun placesItself(original: Boolean): Boolean =
    original && !PlayerSettings.compactMiniplayer.value && !PlayerSettings.disableMiniplayer.value && customWidthDip == null

@Export external fun moveTo(sizing: Any, rect: Rect)

/** Asks for the place again after what it depends on changed; YouTube itself only asks when it moves the miniplayer. */
internal fun placeAgain() {
    lastSizing.get()?.let { moveTo(it, Rect(requestedRect)) }
}

private fun Rect.belowScreen(): Rect {
    val screen = YouTubeContext.mainActivity?.window?.decorView ?: return this
    return Rect(this).apply { offsetTo(left, screen.height) }
}
