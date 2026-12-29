// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.follows

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.style.ReplacementSpan
import app.reseam.bundle.dpToPx
import app.reseam.bundle.themeColor
import kotlin.math.roundToInt

private const val TEXT_SCALE = 0.72f
private const val BACKGROUND = "igds_color_secondary_button_background_strong"
private const val TEXT = "igds_color_secondary_text"

internal class FollowsYouPill(context: Context) : ReplacementSpan() {
    private val horizontalPadding = context.resources.dpToPx(8, rounded = false)
    private val verticalPadding = context.resources.dpToPx(3, rounded = false)
    private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.themeColor(BACKGROUND) }
    private val textColor = context.themeColor(TEXT)

    private fun Paint.label() = Paint(this).apply {
        textSize *= TEXT_SCALE
        typeface = Typeface.create(typeface, Typeface.NORMAL)
        color = textColor
    }

    // The line keeps its height: the pill is no taller than the name it follows.
    override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int, metrics: Paint.FontMetricsInt?): Int {
        metrics?.let(paint::getFontMetricsInt)
        return paint.label().measureText(text, start, end).roundToInt() + 2 * horizontalPadding
    }

    override fun draw(canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
        val label = paint.label()
        val name = paint.fontMetrics
        val metrics = label.fontMetrics
        val center = y + (name.ascent + name.descent) / 2
        val halfHeight = (metrics.descent - metrics.ascent) / 2 + verticalPadding
        canvas.drawRoundRect(x, center - halfHeight, x + getSize(paint, text, start, end, null), center + halfHeight, halfHeight, halfHeight, background)
        canvas.drawText(text, start, end, x + horizontalPadding, center - (metrics.ascent + metrics.descent) / 2, label)
    }
}
