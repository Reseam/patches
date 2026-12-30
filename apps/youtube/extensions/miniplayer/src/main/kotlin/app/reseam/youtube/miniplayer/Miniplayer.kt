// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("Miniplayer")

package app.reseam.youtube.miniplayer

import android.view.View
import android.view.ViewGroup
import app.reseam.bundle.dpToPx
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.player.WatchPage
import app.reseam.youtube.settings.PlayerSettings

private const val DEFAULT_WIDTH_DIP = 192
private const val SCREEN_MARGIN_DIP = 15

internal val customWidthDip: Int?
    get() = PlayerSettings.miniplayerWidthDip.value.toIntOrNull()?.takeIf { it != DEFAULT_WIDTH_DIP }

@Export
fun width(original: Int): Int {
    val requested = customWidthDip ?: return original
    val resources = YouTubeContext.applicationContext.resources
    val metrics = resources.displayMetrics
    val maximum =
        ((metrics.widthPixels / metrics.density).toInt() - SCREEN_MARGIN_DIP).coerceAtLeast(
            DEFAULT_WIDTH_DIP
        )
    return resources.dpToPx(requested.coerceIn(DEFAULT_WIDTH_DIP, maximum))
}

// The compact miniplayer hides the whole overlay itself and acts through these buttons, so they stay.
@Export
fun hideOverlayButton(view: View?) {
    if (PlayerSettings.hideMiniplayerOverlayButtons.value && !PlayerSettings.compactMiniplayer.value) view?.hide()
}

@Export
fun hideSubtext(view: View?) {
    if (PlayerSettings.hideMiniplayerSubtext.value) view?.hide()
}

private fun View.hide() {
    val parent = parent as? ViewGroup
    if (parent != null) parent.removeView(this) else visibility = View.GONE
}

/** A video that starts out minimized, such as the first of a queue, was never on the watch page and stays. */
internal val closesOnMinimize: Boolean
    get() = PlayerSettings.disableMiniplayer.value && when (WatchPage.current) {
        WatchPage.OPEN, WatchPage.FULLSCREEN -> true
        WatchPage.MINIMIZED -> WatchPage.previous != WatchPage.CLOSED
        WatchPage.CLOSED, WatchPage.HIDDEN -> false
    }

@Export
fun watchPageChanged(watchPage: Any) {
    if (!PlayerSettings.disableMiniplayer.value) return
    // The rest of the app has yet to hear of the change, and would hear of the closing first.
    postToMainThread {
        if (closesOnMinimize && WatchPage.current == WatchPage.MINIMIZED) closeWatchPage(watchPage) else placeAgain()
    }
}

@Export external fun closeWatchPage(watchPage: Any)
