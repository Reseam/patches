// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileTopBar")

package app.reseam.x.profile

import android.animation.ValueAnimator
import android.app.Application
import android.content.res.Resources
import android.os.Build
import android.view.WindowInsets
import app.reseam.bundle.resumedActivity
import app.reseam.bundle.trackResumedActivity
import app.reseam.runtime.Export
import app.reseam.x.settings.ProfileSettings
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.reflect.KProperty

private const val SETTLE_MS = 150L

// X takes the header for open when its offset is a bit short of the end, so it goes this much further.
private const val PAST_END = 0.05f

// Compose packs a scroll into a long, the vertical part in the lower half.
private const val VERTICAL = 0xffffffffL

@Export external fun read(state: Any): Float

@Export external fun write(state: Any, value: Float)

@Export fun initTopBar(application: Application) = trackResumedActivity(application)

/**
 * The top bar of one profile. X lets the header collapse to [height], and keeps how far it is scrolled up in [offset].
 * Taking the same from both moves the banner, tabs and posts together. The [tabs] can follow the bar. The banner still
 * covers the status bar then, so what they take goes to [header] instead, or X would scroll the header back.
 */
private class TopBar(height: Any, offset: Any, header: Any, tabs: Any) {
    private var height by State(height)
    private var offset by State(offset)
    private var header by State(header)
    private val tabs by State(tabs)

    private var fullHeight = this.height
    private var writtenHeight = fullHeight
    private var fullHeader = this.header
    private var writtenHeader = fullHeader
    private var hidden = 0f
    private var settling: ValueAnimator? = null

    // The banner keeps covering the status bar.
    private val hideableBar get() = (fullHeight - statusBarHeight()).coerceAtLeast(0f)
    private val hideable get() = hideableBar + if (ProfileSettings.hideProfileTabs.value) abs(tabs) else 0f

    // The tabs hide once the bar is gone.
    var hiddenTabs = 0f
        private set

    // The name and buttons leave the screen, so they move a bit faster than the rest.
    fun contentOffset(): Float {
        val shown = height
        return if (hideableBar == 0f || shown != writtenHeight) 0f else -(fullHeight - shown) * fullHeight / hideableBar
    }

    /** Moves the bar by [scroll], and returns how much of it that took. */
    fun scrollBy(scroll: Float): Float {
        settling?.cancel()
        return -hide(hidden - scroll)
    }

    /** Shows the bar when X opens the header by itself. */
    fun show() {
        if (hidden == 0f) return
        settling?.cancel()
        hide(0f)
    }

    fun settle() {
        val end = if (hidden * 2 < hideable) 0f else hideable
        if (hidden == end) return
        settling = ValueAnimator.ofFloat(hidden, end).setDuration(SETTLE_MS).apply {
            addUpdateListener { hide(it.animatedValue as Float) }
            start()
        }
    }

    private fun hide(target: Float): Float {
        val opened = (offset - end()).coerceAtLeast(0f)
        val before = hidden
        followX()
        val change = target.coerceIn(0f, hideable) - hidden
        hidden += change
        if (before == 0f && hidden == 0f) return 0f
        val hiddenBar = hidden.coerceAtMost(hideableBar)
        hiddenTabs = hidden - hiddenBar
        writtenHeight = fullHeight - hiddenBar
        height = writtenHeight
        writtenHeader = fullHeader - hiddenTabs
        header = writtenHeader
        offset = if (hidden == 0f || opened > 0f) end() + opened else end() - PAST_END
        return change
    }

    private fun end(): Float = (height + header).coerceAtMost(0f)

    /** Takes over the heights X measured since, also while the bar is hidden. A new one of the bar shows it. */
    private fun followX() {
        if (header != writtenHeader) fullHeader = header
        if (height == writtenHeight) return
        fullHeight = height
        hidden = 0f
    }
}

/** A number X keeps in [state], which goes when X is done with the profile. Holding on to it would keep it in [bars]. */
private class State(state: Any) {
    private val state = WeakReference(state)

    operator fun getValue(bar: TopBar, property: KProperty<*>): Float = state.get()?.let(::read) ?: 0f

    operator fun setValue(bar: TopBar, property: KProperty<*>, value: Float) {
        write(state.get() ?: return, value)
    }
}

private val bars = WeakHashMap<Any, TopBar>()
private var drawn: TopBar? = null
private var scrolled: TopBar? = null
private var scroll = 0L

@Export
fun draws(height: Any, offset: Any, header: Any, tabs: Any) {
    drawn = bars.getOrPut(height) { TopBar(height, offset, header, tabs) }
}

/** Where the tabs go, from the [position] X keeps under the bar. */
@Export fun tabsPosition(height: Any, position: Float): Float = position - (bars[height]?.hiddenTabs ?: 0f)

/** In dp, as Compose takes it. Reading the height here makes X draw the bar again when it changes. */
@Export
fun contentOffset(): Float = (drawn?.contentOffset() ?: 0f) / Resources.getSystem().displayMetrics.density

@Export
fun scrollStarts() {
    scrolled = null
}

@Export
fun scrolls(height: Any, available: Long) {
    scrolled = bars[height]
    scroll = available
}

@Export
fun scrollEnds(height: Any) {
    bars[height]?.settle()
}

/** Hides or shows the bar with what the header left of a scroll, which is all of it once it is collapsed. */
@Export
fun takeScroll(taken: Long): Long {
    val bar = scrolled ?: return taken
    val byHeader = vertical(taken)
    if (abs(byHeader) >= 1f) bar.show()
    val used = byHeader + bar.scrollBy(vertical(scroll) - byHeader)
    return (taken and VERTICAL.inv()) or (used.toRawBits().toLong() and VERTICAL)
}

private fun vertical(packed: Long): Float = Float.fromBits((packed and VERTICAL).toInt())

private fun statusBarHeight(): Float {
    val insets = resumedActivity()?.window?.decorView?.rootWindowInsets ?: return 0f
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return insets.getInsets(WindowInsets.Type.statusBars()).top.toFloat()
    @Suppress("DEPRECATION")
    return insets.systemWindowInsetTop.toFloat()
}
