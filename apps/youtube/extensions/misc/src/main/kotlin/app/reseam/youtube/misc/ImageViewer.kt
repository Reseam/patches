// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.misc

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import app.reseam.bundle.Logger
import app.reseam.bundle.mainThreadHandler
import app.reseam.bundle.openHttp
import app.reseam.youtube.core.dp
import app.reseam.youtube.settings.YouTubeStrings
import java.io.IOException
import java.nio.ByteBuffer
import kotlin.concurrent.thread
import kotlin.math.abs

private const val MAX_SCALE = 6f
private const val DOUBLE_TAP_SCALE = 2.5f
private const val SETTLE_MILLISECONDS = 200L
private const val TIMEOUT_MILLISECONDS = 15_000
private const val CONTROL_BACKGROUND = 0x80000000.toInt()

/** Shows images in fullscreen: swipe sideways for the next one, pinch or double-tap to zoom, swipe down or go back to close. */
@SuppressLint("ClickableViewAccessibility")
internal class ImageViewer(context: Context, private val urls: List<String>, private var current: Int) :
    Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen) {
    private val pages = urls.map { Page(context, it) }
    private val position = TextView(context).apply {
        setTextColor(Color.WHITE)
        textSize = 16f
        gravity = Gravity.CENTER
        setPadding(dp(16f), 0, dp(16f), 0)
        background = controlBackground()
    }
    private var dragX = 0f
    private var dragY = 0f
    private var settling: ValueAnimator? = null

    private val screen: FrameLayout = FrameLayout(context).apply {
        setBackgroundColor(Color.BLACK)
        pages.forEach { addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)) }
        if (urls.size > 1) addView(position, controlLayout(WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
        addView(closeButton(context), controlLayout(dp(48f), Gravity.END))
        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> place() }
    }

    private val scaling = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            pages[current].zoom(detector.scaleFactor, detector.focusX, detector.focusY)
            return true
        }
    }).apply { isQuickScaleEnabled = false }

    private val moving = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(event: MotionEvent) = true

        override fun onScroll(first: MotionEvent?, event: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
            val page = pages[current]
            when {
                page.isZoomed -> page.move(-distanceX, -distanceY)
                event.pointerCount > 1 -> return true
                dragY != 0f || dragX == 0f && abs(distanceY) > abs(distanceX) -> dragY -= distanceY
                else -> dragX -= distanceX
            }
            place()
            return true
        }

        override fun onFling(first: MotionEvent?, event: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
            if (dragX != 0f && dragX * velocityX > 0) turnPage()
            return true
        }

        override fun onSingleTapUp(event: MotionEvent): Boolean {
            pages[current].retry()
            return true
        }

        override fun onDoubleTap(event: MotionEvent): Boolean {
            pages[current].run { zoom(if (isZoomed) 0f else DOUBLE_TAP_SCALE, event.x, event.y) }
            return true
        }
    })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(screen)
        screen.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) settling?.end()
            scaling.onTouchEvent(event)
            moving.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) release()
            true
        }
        select(current)
    }

    private fun closeButton(context: Context) = ImageButton(context).apply {
        setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
        background = controlBackground()
        contentDescription = YouTubeStrings.imageViewerClose
        setOnClickListener { dismiss() }
    }

    private fun controlLayout(width: Int, side: Int) =
        FrameLayout.LayoutParams(width, dp(48f), Gravity.TOP or side).apply { setMargins(dp(8f), dp(8f), dp(8f), 0) }

    /** Keeps the controls readable over a bright image. */
    private fun controlBackground() = GradientDrawable().apply {
        setColor(CONTROL_BACKGROUND)
        cornerRadius = dp(24f).toFloat()
    }

    private fun select(index: Int) {
        pages[current].reset()
        current = index
        position.text = "${index + 1}/${urls.size}"
        pages.forEachIndexed { other, page ->
            page.importantForAccessibility =
                if (other == index) View.IMPORTANT_FOR_ACCESSIBILITY_YES else View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            if (abs(other - index) <= 1) page.load()
        }
        pages[index].contentDescription = YouTubeStrings.imageViewerPosition(index + 1, urls.size)
    }

    private fun turnPage() {
        val next = if (dragX < 0) current + 1 else current - 1
        if (next !in urls.indices) return
        dragX += if (dragX < 0) screen.width else -screen.width
        select(next)
    }

    private fun release() {
        if (dragY > screen.height / 6) return dismiss()
        if (abs(dragX) > screen.width / 3) turnPage()
        val fromX = dragX
        val fromY = dragY
        settling = ValueAnimator.ofFloat(1f, 0f).setDuration(SETTLE_MILLISECONDS).apply {
            addUpdateListener {
                dragX = fromX * it.animatedValue as Float
                dragY = fromY * it.animatedValue as Float
                place()
            }
            start()
        }
    }

    private fun place() = pages.forEachIndexed { index, page ->
        page.translationX = (index - current) * screen.width + dragX
        page.translationY = if (index == current) dragY else 0f
    }
}

private class Page(context: Context, private val url: String) : FrameLayout(context) {
    private val image = ImageView(context).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
    private val progress = ProgressBar(context)
    private val failure = TextView(context).apply {
        text = YouTubeStrings.imageViewerFailed
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        visibility = View.GONE
    }
    private var loading = false

    val isZoomed get() = image.scaleX > 1f

    init {
        addView(image, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        addView(progress, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        addView(failure, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
    }

    fun load() {
        if (loading || image.drawable != null) return
        loading = true
        progress.visibility = View.VISIBLE
        failure.visibility = View.GONE
        thread(name = "reseam-image-viewer") {
            val drawable = try {
                download()
            } catch (error: IOException) {
                Logger.error(error) { "Could not load a post image" }
                null
            }
            mainThreadHandler().post { show(drawable) }
        }
    }

    fun retry() {
        if (failure.visibility == View.VISIBLE) load()
    }

    /** Scales by [factor], within the limits, keeping the point at ([focusX], [focusY]) in place. */
    fun zoom(factor: Float, focusX: Float, focusY: Float) {
        val to = (image.scaleX * factor).coerceIn(1f, MAX_SCALE)
        val ratio = to / image.scaleX
        val x = focusX - width / 2f
        val y = focusY - height / 2f
        image.scaleX = to
        image.scaleY = to
        place(x - (x - image.translationX) * ratio, y - (y - image.translationY) * ratio)
    }

    fun move(x: Float, y: Float) = place(image.translationX + x, image.translationY + y)

    fun reset() = zoom(0f, 0f, 0f)

    private fun place(x: Float, y: Float) {
        val drawable = image.drawable ?: return
        val fit = minOf(width / drawable.intrinsicWidth.toFloat(), height / drawable.intrinsicHeight.toFloat())
        val roomX = maxOf(0f, (drawable.intrinsicWidth * fit * image.scaleX - width) / 2)
        val roomY = maxOf(0f, (drawable.intrinsicHeight * fit * image.scaleY - height) / 2)
        image.translationX = x.coerceIn(-roomX, roomX)
        image.translationY = y.coerceIn(-roomY, roomY)
    }

    private fun download(): Drawable {
        val bytes = openHttp(url) {
            connectTimeout = TIMEOUT_MILLISECONDS
            readTimeout = TIMEOUT_MILLISECONDS
            inputStream.use { it.readBytes() }
        }
        if (Build.VERSION.SDK_INT >= 28) return ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
        return BitmapDrawable(resources, BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: throw IOException("Not an image"))
    }

    private fun show(drawable: Drawable?) {
        loading = false
        progress.visibility = View.GONE
        failure.visibility = if (drawable == null) View.VISIBLE else View.GONE
        image.setImageDrawable(drawable)
        (drawable as? Animatable)?.start()
    }
}
