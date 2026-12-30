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
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.PlayerSettings
import java.util.Collections
import java.util.WeakHashMap

// The floating miniplayer's button pauses, plays or replays.
private const val BUTTON_PAUSES = 1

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

/** Every video that loads, which includes the ones a feed plays in its cards. */
@Export
fun onVideoMetadata(videoTitle: String?, channel: String?) {
    if (PlayerType.current != PlayerType.INLINE_MINIMAL) setMetadata(videoTitle, channel)
}

internal fun setMetadata(videoTitle: String?, channel: String?) {
    title = videoTitle
    author = channel
    bindAll()
}

@Export
fun setInset(value: Int) {
    inset = value
}

@Export
fun setPlayButtonState(state: Int) {
    val isPlaying = state == BUTTON_PAUSES
    if (isPlaying == playing) return
    playing = isPlaying
    bindAll()
}

/** The floating miniplayer's place in the bar, so that YouTube animates the player to and from it. */
internal fun barRect(rect: Rect): Rect {
    val activity = YouTubeContext.mainActivity ?: return rect
    val height = activity.dimension("floaty_bar_height")
    // Until the watch page is laid out for the new orientation, its views report the previous one.
    val watchLayout = (activity.window.decorView.findByName("watch_player")?.parent as? View)
        ?.takeIf { it.isLandscape == (activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) }
    val bottom = watchLayout?.navigationTop() ?: (rect.bottom + inset)
    return Rect(0, bottom - height, videoWidth(height), bottom)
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

// YouTube inflates the bar's views on the first minimize. A layout that then lacks one of the views keeps no bar.
private fun bar(watchLayout: View): CompactBar? {
    existingBar(watchLayout)?.let { return it }
    if (watchLayout in failedLayouts) return null
    if (watchLayout.findByName("floaty_bar_controls_view") == null) return null
    return runCatching { CompactBar(watchLayout as ViewGroup) }
        .onSuccess { bars += it }
        .onFailure {
            failedLayouts += watchLayout
            Logger.error(it) { "Compact miniplayer failed to initialize" }
        }
        .getOrNull()
}
