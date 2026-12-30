// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ZoomedImages")

package app.reseam.youtube.misc

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.os.Build
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import app.reseam.runtime.Export
import app.reseam.youtube.settings.AppearanceSettings

private const val CLOSED_SCALE = 1.05f
private const val MAX_SCALE = 10f
private const val SETTLE_MILLISECONDS = 150L

private var zoomed: ZoomedImage? = null

/** Whichever part of YouTube zooms the image. */
@Export
interface Pinch {
    /** YouTube's own end of a pinch: moves the copy of the image back to its place in [post] and removes it. */
    @Export fun patch_release(post: View?)
}

/** Called whenever YouTube is about to end a pinch, which happens for every touch left over from it. True keeps the image. */
@Export
fun keep(pinch: Pinch, image: ImageView?, post: View?): Boolean {
    if (!AppearanceSettings.keepPostImagesZoomed.value || image == null) return false
    val current = zoomed?.takeIf { it.image === image }
    if (current == null && image.scaleX < CLOSED_SCALE) return false
    return (current ?: ZoomedImage(image) { pinch.patch_release(post) }.also { zoomed = it }).keep()
}

/** The copy of an image that YouTube draws over everything during a pinch, moved by touches of its own once the pinch ends. */
@SuppressLint("ClickableViewAccessibility")
private class ZoomedImage(val image: ImageView, private val release: () -> Unit) {
    private val overlay = image.parent as ViewGroup
    private var pinchScale = 0f
    private var scale = 1f
    private var x = 0f
    private var y = 0f
    private var closing = false
    private var settling: ValueAnimator? = null
    private val back = if (Build.VERSION.SDK_INT >= 33) OnBackInvokedCallback(::close) else null

    private val scaling = ScaleGestureDetector(overlay.context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val to = (scale * detector.scaleFactor).coerceIn(1f, MAX_SCALE)
            // The point between the fingers stays under them.
            x = detector.focusX - image.pivotX - (detector.focusX - image.pivotX - x) * to / scale
            y = detector.focusY - image.pivotY - (detector.focusY - image.pivotY - y) * to / scale
            scale = to
            show()
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            if (scale < CLOSED_SCALE) close()
        }
    }).apply { isQuickScaleEnabled = false }

    private val moving = GestureDetector(overlay.context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(event: MotionEvent) = true

        override fun onScroll(first: MotionEvent?, event: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
            x -= distanceX
            y -= distanceY
            show()
            return true
        }

        override fun onDoubleTap(event: MotionEvent): Boolean {
            close()
            return true
        }
    })

    init {
        overlay.setOnTouchListener { _, event ->
            if (closing) return@setOnTouchListener true
            if (event.actionMasked == MotionEvent.ACTION_DOWN) settling?.cancel()
            scaling.onTouchEvent(event)
            moving.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) settle()
            true
        }
        overlay.isFocusableInTouchMode = true
        overlay.requestFocus()
        overlay.setOnKeyListener { _, key, event ->
            (key == KeyEvent.KEYCODE_BACK).also { if (it && event.action == KeyEvent.ACTION_UP) close() }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            overlay.findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, checkNotNull(back))
        }
        overlay.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) = Unit

            override fun onViewDetachedFromWindow(view: View) = forget()
        })
    }

    fun keep(): Boolean {
        if (closing) return false
        // YouTube has just placed the image for the pinch. That counts only when the pinch went on.
        if (image.scaleX != pinchScale) {
            pinchScale = image.scaleX
            scale = image.scaleX
            x = image.translationX
            y = image.translationY
            settle()
        }
        show()
        return true
    }

    private fun show() {
        image.scaleX = scale
        image.scaleY = scale
        image.translationX = x
        image.translationY = y
    }

    // An image larger than the screen covers it, a smaller one stays inside it.
    private fun settle() {
        if (closing) return
        val fromX = x
        val fromY = y
        val toX = settled(x, image.pivotX, image.width, overlay.width)
        val toY = settled(y, image.pivotY, image.height, overlay.height)
        settling?.cancel()
        settling = ValueAnimator.ofFloat(0f, 1f).setDuration(SETTLE_MILLISECONDS).apply {
            addUpdateListener {
                x = fromX + (toX - fromX) * it.animatedFraction
                y = fromY + (toY - fromY) * it.animatedFraction
                show()
            }
            start()
        }
    }

    private fun settled(position: Float, pivot: Float, length: Int, space: Int): Float {
        // Where the scaled image starts when it is not moved.
        val start = pivot - pivot * scale
        val room = space - length * scale
        return position.coerceIn(minOf(0f, room) - start, maxOf(0f, room) - start)
    }

    private fun close() {
        if (closing) return
        closing = true
        settling?.cancel()
        release()
        forget()
    }

    private fun forget() {
        if (Build.VERSION.SDK_INT >= 33) {
            overlay.findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(checkNotNull(back))
        }
        if (zoomed === this) zoomed = null
    }
}
