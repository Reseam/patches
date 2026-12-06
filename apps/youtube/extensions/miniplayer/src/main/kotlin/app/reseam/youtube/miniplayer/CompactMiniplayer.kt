// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CompactMiniplayer")

package app.reseam.youtube.miniplayer

import android.content.res.Configuration
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import app.reseam.bundle.Logger
import app.reseam.bundle.isMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.settings.PlayerSettings
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

// A bar lives as long as its views, whose click listeners hold it.
private val bars = Collections.newSetFromMap(WeakHashMap<CompactBar, Boolean>())
private val failedLayouts = Collections.newSetFromMap(WeakHashMap<View, Boolean>())
internal var title: String? = null
    private set
internal var author: String? = null
    private set
internal var playing = false
    private set
private var inset = 0
private var lastSizing = WeakReference<Any>(null)
private val requestedRect = Rect()

@Export
fun setMetadata(videoTitle: String?, channel: String?) {
    title = videoTitle
    author = channel
    bindAll()
}

@Export
fun setInset(value: Int) {
    inset = value
}

@Export
fun setVideoState(state: Enum<*>?) {
    val isPlaying = state?.name == "PLAYING"
    if (isPlaying == playing) return
    playing = isPlaying
    bindAll()
}

/** Moves the floating miniplayer into the bar, so that YouTube animates the player to and from it. */
@Export
fun floatingRect(sizing: Any, rect: Rect): Rect {
    if (!PlayerSettings.compactMiniplayer.value) return rect
    lastSizing = WeakReference(sizing)
    requestedRect.set(rect)
    val activity = YouTubeContext.mainActivity ?: return rect
    val height = activity.dimension("floaty_bar_height")
    // Until the watch page is laid out for the new orientation, its views report the previous one.
    val watchLayout = (activity.window.decorView.findByName("watch_player")?.parent as? View)
        ?.takeIf { it.isLandscape == (activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) }
    val bottom = watchLayout?.navigationTop() ?: (rect.bottom + inset)
    return Rect(0, bottom - height, videoWidth(height), bottom)
}

@Export external fun applyFloatingRect(sizing: Any, rect: Rect)

// YouTube sizes the miniplayer while a full-screen page still holds the navigation bar's old place, and not again once it settles.
internal fun placeAgain() {
    lastSizing.get()?.let { applyFloatingRect(it, Rect(requestedRect)) }
}

@Export
fun layout(watchLayout: View) {
    if (PlayerSettings.compactMiniplayer.value) bar(watchLayout)?.layout(enabled = true)
    else existingBar(watchLayout)?.layout(enabled = false)
}

@Export
fun ownsTouch(watchLayout: View, event: MotionEvent): Boolean = existingBar(watchLayout)?.ownsTouch(event) == true

@Export
fun interceptTouch(watchLayout: View, event: MotionEvent): Boolean = existingBar(watchLayout)?.intercept(event) == true

@Export
fun touch(watchLayout: View, event: MotionEvent): Boolean = existingBar(watchLayout)?.touch(event) == true

private fun bindAll() {
    bars.toList().forEach { bar -> if (isMainThread()) bar.bind() else bar.post { bar.bind() } }
}

private fun existingBar(watchLayout: View): CompactBar? = bars.firstOrNull { it.layout === watchLayout }

// YouTube inflates the bar's views on the first minimize, and the player's overlays once a video loads.
// A layout that then lacks one of the views keeps no bar.
private fun bar(watchLayout: View): CompactBar? {
    existingBar(watchLayout)?.let { return it }
    if (watchLayout in failedLayouts) return null
    if (watchLayout.findByName("floaty_bar_controls_view") == null || watchLayout.findByName("player_overlays") == null) return null
    return runCatching { CompactBar(watchLayout as ViewGroup) }
        .onSuccess { bars += it }
        .onFailure {
            failedLayouts += watchLayout
            Logger.error(it) { "Compact miniplayer failed to initialize" }
        }
        .getOrNull()
}
