// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.emoji

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.style.ReplacementSpan
import kotlin.math.roundToInt

private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)

internal class EmojiSpan(private val image: Bitmap) : ReplacementSpan() {
    override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, metrics: Paint.FontMetricsInt?): Int {
        metrics?.let(paint::getFontMetricsInt)
        return width(paint).roundToInt()
    }

    override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
        val line = paint.fontMetrics
        canvas.drawBitmap(image, null, RectF(x, y + line.ascent, x + width(paint), y + line.descent), smooth)
    }

    // Instagram redraws a message when its spans differ.
    override fun equals(other: Any?): Boolean = other is EmojiSpan && other.image === image

    override fun hashCode(): Int = image.hashCode()

    private fun width(paint: Paint): Float = paint.fontMetrics.let { (it.descent - it.ascent) * image.width / image.height }
}
