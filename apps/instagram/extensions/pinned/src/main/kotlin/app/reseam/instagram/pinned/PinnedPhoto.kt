// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.pinned

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable

private const val PHOTO_SHARE = 0.68f

internal class PinnedPhoto(private val photo: Drawable, private val box: Int, val send: ReelSend) : Drawable(), Drawable.Callback {
    private val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 0, 0, 0) }
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = box * 0.05f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init {
        photo.callback = this
    }

    override fun getIntrinsicWidth() = box

    override fun getIntrinsicHeight() = box

    override fun onBoundsChange(bounds: Rect) {
        photo.setBounds(0, 0, photo.intrinsicWidth, photo.intrinsicHeight)
    }

    override fun draw(canvas: Canvas) {
        val saved = canvas.save()
        canvas.translate(bounds.exactCenterX() - photo.intrinsicWidth / 2f, bounds.exactCenterY() - photo.intrinsicHeight / 2f)
        photo.draw(canvas)
        stateOf(send)?.let { drawState(canvas, it) }
        canvas.restoreToCount(saved)
    }

    private fun drawState(canvas: Canvas, state: SendState) {
        val center = photo.intrinsicWidth / 2f
        canvas.drawCircle(center, center, center, scrim)
        val unit = photo.intrinsicWidth / 24f
        val path = Path()
        when (state) {
            SendState.SENDING -> listOf(7f, 12f, 17f).forEach { path.addCircle(it * unit, center, unit * 0.4f, Path.Direction.CW) }
            SendState.SENT -> {
                path.moveTo(7f * unit, 12.5f * unit)
                path.lineTo(10.5f * unit, 16f * unit)
                path.lineTo(17f * unit, 8.5f * unit)
            }
            SendState.FAILED -> {
                path.moveTo(center, 7f * unit)
                path.lineTo(center, 13f * unit)
                path.addCircle(center, 17f * unit, unit * 0.2f, Path.Direction.CW)
            }
        }
        canvas.drawPath(path, mark)
    }

    override fun setAlpha(alpha: Int) {
        photo.alpha = alpha
    }

    override fun setColorFilter(filter: ColorFilter?) {
        photo.colorFilter = filter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    override fun invalidateDrawable(who: Drawable) = invalidateSelf()

    override fun scheduleDrawable(who: Drawable, what: Runnable, at: Long) = scheduleSelf(what, at)

    override fun unscheduleDrawable(who: Drawable, what: Runnable) = unscheduleSelf(what)

    companion object {
        fun photoSize(box: Int) = (box * PHOTO_SHARE).toInt()
    }
}
