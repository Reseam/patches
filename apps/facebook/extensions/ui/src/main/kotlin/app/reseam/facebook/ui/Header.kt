// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Header")

package app.reseam.facebook.ui

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.widget.ImageView
import app.reseam.facebook.settings.ThemeSettings
import app.reseam.runtime.Export

private class TextDrawable(private val text: String, height: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textSize = height * 0.9f
    }
    private val width = paint.measureText(text).toInt()
    private val height = height

    override fun draw(canvas: Canvas) {
        canvas.drawText(text, bounds.left.toFloat(), bounds.exactCenterY() - (paint.ascent() + paint.descent()) / 2, paint)
    }

    override fun getIntrinsicWidth() = width

    override fun getIntrinsicHeight() = height

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    // The logo view tints its drawable with Facebook's wordmark color.
    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    override fun setTintList(tint: ColorStateList?) {
        paint.color = tint?.getColorForState(state, tint.defaultColor) ?: paint.color
        invalidateSelf()
    }

    @Deprecated("Deprecated in Drawable")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

@Export
fun replaceLogo(logo: ImageView) {
    val text = ThemeSettings.headerText.value.trim().takeIf { it.isNotEmpty() } ?: return
    val height = logo.drawable?.intrinsicHeight?.takeIf { it > 0 } ?: return
    logo.setImageDrawable(TextDrawable(text, height))
    logo.contentDescription = text
}
