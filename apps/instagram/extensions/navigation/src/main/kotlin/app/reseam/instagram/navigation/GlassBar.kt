// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GlassBar")

package app.reseam.instagram.navigation

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.graphics.drawable.InsetDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import app.reseam.bundle.dpToPx
import app.reseam.runtime.Export

private const val BLUR_DP = 14
private const val SATURATION = 1.6f
private const val TINT_ALPHA = 0.6f

@Export
fun overGlass(background: InsetDrawable, bar: View): InsetDrawable =
    if (barStyle == GLASS) GlassBackground(background, Rect().also(background::getPadding), bar) else background

/**
 * Shows what lies behind the bar, blurred, through its pill. Instagram colours and measures the pill it finds directly
 * inside the bar's InsetDrawable, so the glass takes the place of that drawable and leaves the pill as it is.
 */
private class GlassBackground(background: InsetDrawable, insets: Rect, private val bar: View) :
    InsetDrawable(background.drawable, insets.left, insets.top, insets.right, insets.bottom), ViewTreeObserver.OnPreDrawListener {
    private val pill = background.drawable!!
    private val backdrop = RenderNode("reseam_glass_backdrop").apply { setRenderEffect(blur(bar.resources.dpToPx(BLUR_DP).toFloat())) }
    private val tint = RenderNode("reseam_glass_tint").apply { alpha = TINT_ALPHA }
    private val siblings = SiblingRenderer(bar.context)
    private var recorded: Backdrop? = null

    init {
        // A view reports only a change of visibility, and a new drawable counts as visible.
        setVisible(false, false)
    }

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val changed = super.setVisible(visible, restart)
        when {
            !changed -> Unit
            visible -> bar.viewTreeObserver.addOnPreDrawListener(this)
            else -> release()
        }
        return changed
    }

    override fun onPreDraw(): Boolean {
        val current = Backdrop(viewsBehindBar(), bar.x, bar.y)
        if (current != recorded) {
            recorded = current
            recordBackdrop()
        }
        return true
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val shape = Outline().apply { setRoundRect(0, 0, pill.bounds.width(), pill.bounds.height(), pill.bounds.height() / 2f) }
        for (node in listOf(backdrop, tint)) {
            node.setPosition(pill.bounds)
            node.setOutline(shape)
            node.clipToOutline = true
        }
        recordBackdrop()
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        if (!canvas.isHardwareAccelerated) return
        tint.record(pill.bounds.left.toFloat(), pill.bounds.top.toFloat(), pill::draw)
        canvas.drawRenderNode(backdrop)
        canvas.drawRenderNode(tint)
    }

    private fun viewsBehindBar(): List<View> {
        val parent = bar.parent as ViewGroup
        return (0 until parent.indexOfChild(bar)).map(parent::getChildAt).filter { it.visibility == View.VISIBLE }
    }

    private fun recordBackdrop() {
        val (views, barX, barY) = recorded ?: return
        backdrop.record(barX + pill.bounds.left, barY + pill.bounds.top) { canvas ->
            views.forEach { siblings.draw(canvas, it, bar.drawingTime) }
        }
    }

    private fun release() {
        bar.viewTreeObserver.removeOnPreDrawListener(this)
        recorded = null
        backdrop.discardDisplayList()
    }
}

private data class Backdrop(val views: List<View>, val barX: Float, val barY: Float)

/**
 * Draws views of another parent by reference to their own render nodes, which only a ViewGroup can reach. What moves or
 * changes in them shows without being recorded again.
 */
private class SiblingRenderer(context: Context) : ViewGroup(context) {
    init {
        // Clipping would leave out a view that is outside the pill now and moves behind it later.
        clipChildren = false
    }

    fun draw(canvas: Canvas, view: View, drawingTime: Long) = drawChild(canvas, view, drawingTime)

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) = Unit
}

private fun blur(radius: Float): RenderEffect {
    val saturated = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(SATURATION) })
    return RenderEffect.createColorFilterEffect(saturated, RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
}

private inline fun RenderNode.record(left: Float, top: Float, draw: (Canvas) -> Unit) {
    val canvas = beginRecording()
    canvas.translate(-left, -top)
    draw(canvas)
    endRecording()
}
