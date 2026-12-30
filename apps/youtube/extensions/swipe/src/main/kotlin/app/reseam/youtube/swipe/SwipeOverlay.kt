// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import app.reseam.youtube.settings.PlayerControlsSettings

internal class SwipeOverlay(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var feedback = SwipeFeedback("", "", 0f, Color.WHITE)

    override fun onDraw(canvas: Canvas) {
        val style = PlayerControlsSettings.swipeOverlayStyle.value
        if (style == "NONE") return
        paint.textSize =
            swipeNumber(PlayerControlsSettings.swipeTextOverlaySize, 22f, 10f, 48f) *
                resources.displayMetrics.scaledDensity
        if (PlayerControlsSettings.swipeOverlayPosition.value == "TOP") drawAtTop(canvas, style)
        else drawInCenter(canvas, style)
    }

    private fun drawInCenter(canvas: Canvas, style: String) {
        val cx = width / 2f
        val cy = height / 2f
        drawBackground(canvas, cx - 100 * density, cy - 65 * density, cx + 100 * density, cy + 65 * density, 16 * density)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(feedback.label, cx, cy - 12 * density, paint)
        canvas.drawText(feedback.text, cx, cy + 18 * density, paint)
        when (style) {
            "CIRCULAR" -> drawRing(canvas, cx, cy, 55 * density, 4 * density)
            "PROGRESS" -> drawBar(canvas, cx - 80 * density, cy + 40 * density, 160 * density, 4 * density)
        }
    }

    /** A slim pill clear of a camera cutout. An icon stands in for the words, a value without one keeps its text. */
    private fun drawAtTop(canvas: Canvas, style: String) {
        paint.textSize *= TOP_TEXT_SCALE
        val icon = feedback.icon
        val text =
            when {
                icon == null -> "${feedback.label}  ${feedback.text}"
                style == "TEXT" -> feedback.text
                else -> ""
            }
        val iconSize = if (icon == null) 0f else 18 * density
        val textWidth = paint.measureText(text)
        val indicatorWidth =
            when (style) {
                "CIRCULAR" -> 16 * density
                "PROGRESS" -> 120 * density
                else -> 0f
            }
        val gap = 10 * density
        val parts = listOf(iconSize, textWidth, indicatorWidth).filter { it > 0 }
        val contentWidth = parts.sum() + gap * (parts.size - 1)
        val padding = 12 * density
        val height = maxOf(28 * density, paint.descent() - paint.ascent() + 8 * density)
        val top = topInset + 12 * density
        val cy = top + height / 2
        var x = (width - contentWidth) / 2
        drawBackground(canvas, x - padding, top, x + contentWidth + padding, top + height, height / 2)
        if (icon != null) {
            icon.setTint(feedback.color)
            icon.setBounds(x.toInt(), (cy - iconSize / 2).toInt(), (x + iconSize).toInt(), (cy + iconSize / 2).toInt())
            icon.draw(canvas)
            x += iconSize + gap
        }
        if (text.isNotEmpty()) {
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(text, x, cy - (paint.ascent() + paint.descent()) / 2, paint)
            x += textWidth + gap
        }
        when (style) {
            "CIRCULAR" -> drawRing(canvas, x + indicatorWidth / 2, cy, indicatorWidth / 2 - density, 2 * density)
            "PROGRESS" -> drawBar(canvas, x, cy - 1.5f * density, indicatorWidth, 3 * density)
        }
    }

    private val topInset: Int
        get() =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) rootWindowInsets?.displayCutout?.safeInsetTop ?: 0
            else 0

    private fun drawBackground(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, radius: Float) {
        val alpha = swipeNumber(PlayerControlsSettings.swipeOverlayBackgroundOpacity, 70f, 0f, 100f) * 2.55f
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(alpha.toInt(), 0, 0, 0)
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint)
        paint.color = feedback.color
    }

    private fun drawRing(canvas: Canvas, cx: Float, cy: Float, radius: Float, stroke: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        drawTrack { canvas.drawCircle(cx, cy, radius, paint) }
        canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, -90f, 360 * feedback.progress, false, paint)
    }

    private fun drawBar(canvas: Canvas, left: Float, top: Float, length: Float, thickness: Float) {
        fun draw(end: Float) = canvas.drawRoundRect(left, top, end, top + thickness, thickness / 2, thickness / 2, paint)
        drawTrack { draw(left + length) }
        draw(left + length * feedback.progress)
    }

    private inline fun drawTrack(draw: () -> Unit) {
        paint.alpha = (Color.alpha(feedback.color) * TRACK_OPACITY).toInt()
        draw()
        paint.color = feedback.color
    }

    private companion object {
        const val TOP_TEXT_SCALE = .7f
        const val TRACK_OPACITY = .3f
    }
}

internal data class SwipeFeedback(
    val label: String,
    val text: String,
    val progress: Float,
    val color: Int,
    val icon: Drawable? = null,
)
