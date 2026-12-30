// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoZoom")

package app.reseam.youtubemusic.layout

import android.app.Activity
import android.util.Size
import android.view.MotionEvent
import android.view.View
import app.reseam.bundle.useReleasing
import app.reseam.runtime.Export
import java.lang.ref.WeakReference
import kotlin.math.hypot

private const val LARGEST_SCALE = 5f

private var video = WeakReference<View>(null)
private var playerSize: Size? = null
private var isZooming = false
private var lastPinch: Pinch? = null

/** The middle of two fingers and how far they are apart. */
private class Pinch(event: MotionEvent) {
    val x = (event.getX(0) + event.getX(1)) / 2
    val y = (event.getY(0) + event.getY(1)) / 2
    val span = hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
}

/** Leaving fullscreen changes the player's size, which ends the zoom. The [view]'s own size also changes with the video quality. */
@Export
fun onLayout(view: View) {
    video = WeakReference(view)
    val size = (view.parent as View).run { Size(width, height) }
    view.place(if (size == playerSize) view.scaleX else 1f, view.translationX, view.translationY)
    playerSize = size
}

/** Lets two fingers scale and move a fullscreen video. True keeps the touch from the app, until the last finger is up. */
@Export
fun onTouch(activity: Activity, event: MotionEvent): Boolean {
    val action = event.actionMasked
    if (action == MotionEvent.ACTION_DOWN) isZooming = false
    if (!isZooming) {
        if (action != MotionEvent.ACTION_POINTER_DOWN || exitFullscreenButton(activity) == null) return false
        isZooming = true
        cancelTouch(activity, event)
    }
    val pinch = if (action == MotionEvent.ACTION_MOVE && event.pointerCount > 1) Pinch(event) else null
    lastPinch?.let { last -> if (pinch != null) video.get()?.follow(last, pinch) }
    lastPinch = pinch?.takeIf { it.span > 0 }
    return true
}

/** The app saw the first finger go down and would take it for a tap or a swipe. */
private fun cancelTouch(activity: Activity, event: MotionEvent) =
    MotionEvent.obtain(event).useReleasing(MotionEvent::recycle) {
        it.action = MotionEvent.ACTION_CANCEL
        activity.window.superDispatchTouchEvent(it)
    }

/** Keeps the part of the video that was between the fingers between them. */
private fun View.follow(last: Pinch, pinch: Pinch) {
    val player = parent as? View ?: return
    val scale = (scaleX * pinch.span / last.span).coerceIn(1f, LARGEST_SCALE)
    val growth = scale / scaleX
    val (playerX, playerY) = IntArray(2).also(player::getLocationInWindow)
    val centerX = playerX + left + width / 2f
    val centerY = playerY + top + height / 2f
    place(
        scale,
        x = pinch.x - centerX - (last.x - centerX - translationX) * growth,
        y = pinch.y - centerY - (last.y - centerY - translationY) * growth,
    )
}

/** Moves the video no further than its edges. */
private fun View.place(scale: Float, x: Float, y: Float) {
    val player = parent as View
    val roomX = ((width * scale - player.width) / 2).coerceAtLeast(0f)
    val roomY = ((height * scale - player.height) / 2).coerceAtLeast(0f)
    scaleX = scale
    scaleY = scale
    translationX = x.coerceIn(-roomX, roomX)
    translationY = y.coerceIn(-roomY, roomY)
}
