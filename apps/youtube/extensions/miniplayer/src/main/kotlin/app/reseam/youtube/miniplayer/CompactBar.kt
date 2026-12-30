// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.miniplayer

import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import app.reseam.bundle.Logger
import app.reseam.bundle.appString
import app.reseam.bundle.identifier
import kotlin.math.abs

// What the floating miniplayer draws over the video: its controls, before and after the video loads, and the watch time.
private val FLOATING_VIEWS = listOf("player_overlays", "playerless_miniplayer_controls_view", "watch_while_time_bar_view")

internal class CompactBar(val layout: ViewGroup) {
    private val container = layout.find("floaty_bar_controls_view")
    private val player = layout.find("watch_player")
    private val controls = container.find("controls_layout")
    private val titleView = container.find("floaty_title") as TextView
    private val authorView = container.find("floaty_subtitle_text") as TextView
    private val playPause = container.find("floaty_play_pause_button") as ImageView
    private val close = container.find("floaty_close_button")
    private val loading = container.find("progress_bar")
    private val timeBar = layout.find("floaty_bar_time_bar_view") as ViewGroup
    private val timeBarLine = timeBar.getChildAt(0) ?: error("Missing miniplayer view: time bar line")
    private val overriddenVisibility = mutableMapOf<View, Int>()
    private val barHeightId = layout.context.identifier("floaty_bar_height", "dimen")
    private val timeLineId = layout.context.identifier("floaty_inline_time_bar_size", "dimen")
    private val touchSlop = ViewConfiguration.get(layout.context).scaledTouchSlop
    private val bounds = Rect()
    private val location = IntArray(2)
    private var active = false
    private var tracking = false
    private var onButton = false
    private var downX = 0f
    private var downY = 0f
    private var shownPlaying: Boolean? = null

    init {
        playPause.setOnClickListener { clickMiniplayer("modern_miniplayer_overlay_action_button") }
        close.setOnClickListener { clickMiniplayer("modern_miniplayer_close") }
        layout.rootView.findByName("bottom_bar_container")?.addOnLayoutChangeListener { _, _, top, _, _, _, oldTop, _, _ ->
            // YouTube sizes the miniplayer while a full-screen page still holds the bar's old place, and not again once it settles.
            if (active && top != oldTop) layout.post(::placeAgain)
        }
    }

    fun post(action: () -> Unit) = layout.post(action)

    fun layout(enabled: Boolean) {
        val barHeight = layout.resources.getDimensionPixelSize(barHeightId)
        // The player has the slot's size only once minimizing ends, and loses it as soon as expanding starts.
        active = enabled && container.visibility == View.VISIBLE &&
            player.left == 0 && player.height == barHeight && player.width == videoWidth(barHeight)
        if (!active) {
            overriddenVisibility.forEach { (view, visibility) -> view.visibility = visibility }
            overriddenVisibility.clear()
            return
        }
        FLOATING_VIEWS.mapNotNull(layout::findByName).forEach { override(it, View.INVISIBLE) }
        override(controls, View.VISIBLE)
        loading.visibility = View.GONE
        val top = player.top
        val bottom = player.bottom
        container.measure(exactly(layout.width), exactly(barHeight))
        container.layout(0, top, layout.width, bottom)
        controls.measure(exactly(layout.width - player.width), exactly(barHeight))
        controls.layout(player.width, 0, layout.width, barHeight)
        // The time bar draws its line through its middle, which belongs along the bar's bottom edge.
        timeBar.measure(exactly(layout.width), exactly(barHeight))
        val timeBarHeight = timeBarLine.measuredHeight
        val timeBarTop = bottom - layout.resources.getDimensionPixelSize(timeLineId) / 2 - timeBarHeight / 2
        timeBar.measure(exactly(layout.width), exactly(timeBarHeight))
        timeBar.layout(0, timeBarTop, layout.width, timeBarTop + timeBarHeight)
        bounds.set(0, top, layout.width, bottom)
        bind()
    }

    // YouTube may change a view while the bar shows; its latest choice is the one to return to.
    private fun override(view: View, visibility: Int) {
        if (view.visibility == visibility) return
        overriddenVisibility[view] = view.visibility
        view.visibility = visibility
    }

    fun bind() {
        if (!active) return
        if (titleView.text?.toString() != title) titleView.text = title
        if (authorView.text?.toString() != author) authorView.text = author
        if (shownPlaying == playing) return
        shownPlaying = playing
        val context = layout.context
        playPause.setImageResource(context.identifier(if (playing) "yt_fill_pause_vd_theme_24" else "yt_fill_play_arrow_vd_theme_24", "drawable"))
        playPause.contentDescription = context.appString(if (playing) "accessibility_pause" else "accessibility_play")
    }

    fun ownsTouch(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            tracking = active && bounds.contains(event.x.toInt(), event.y.toInt())
            onButton = tracking && (playPause.contains(event) || close.contains(event))
            downX = event.x
            downY = event.y
        }
        return tracking
    }

    fun intercept(event: MotionEvent): Boolean {
        if (event.isLast) tracking = false
        return !onButton
    }

    fun touch(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            val dx = event.x - downX
            val dy = event.y - downY
            when {
                dy < -touchSlop && abs(dy) > abs(dx) -> clickMiniplayer("modern_miniplayer_expand")
                dy > touchSlop && abs(dy) > abs(dx) -> clickMiniplayer("modern_miniplayer_close")
                abs(dx) < touchSlop && abs(dy) < touchSlop -> clickMiniplayer("modern_miniplayer_expand")
            }
        }
        if (event.isLast) tracking = false
        return true
    }

    private fun clickMiniplayer(name: String) {
        layout.findByName(name)?.performClick() ?: Logger.error { "Missing miniplayer button: $name" }
    }

    private fun View.contains(event: MotionEvent): Boolean {
        getLocationOnScreen(location)
        return event.rawX >= location[0] && event.rawX < location[0] + width &&
            event.rawY >= location[1] && event.rawY < location[1] + height
    }
}
