// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.Button
import android.widget.FrameLayout
import app.reseam.bundle.dpToPx
import app.reseam.youtube.core.dp
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.sponsorblock.common.Segment
import java.util.Locale

internal class SponsorBlockOverlay(activity: Activity) : FrameLayout(activity) {
    private val skip =
        Button(activity).apply {
            isAllCaps = false
            setTextColor(Color.WHITE)
            minWidth = 0
            minHeight = 0
            minimumWidth = 0
            minimumHeight = 0
            stateListAnimator = null
            visibility = GONE
        }

    private sealed interface ButtonState {
        data object Hidden : ButtonState

        data class Skipping(val segment: Segment, val shownAt: Long) : ButtonState

        data class Undo(val previous: Skipping?) : ButtonState
    }

    private var buttonState: ButtonState = ButtonState.Hidden
    private val draft = SponsorBlockDraft(this)
    private val dismiss = Runnable {
        buttonState =
            when (val state = buttonState) {
                is ButtonState.Undo -> state.previous ?: ButtonState.Hidden
                else -> state
            }
        skip.visibility = GONE
    }

    private val area = PlayerArea(this)
    private var panel: SegmentPanel? = null
    private val corner = if (VideoSettings.sbSkipButtonPlace.value == "CORNER") CornerPlacement(skip, area) else null
    // YouTube tells nobody when it moves its controls and captions.
    private val placement = ViewTreeObserver.OnPreDrawListener {
        corner?.update()
        panel?.translationY = area.panelTop.toFloat()
        true
    }

    init {
        clipChildren = false
        addView(
            skip,
            if (corner != null) LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.RIGHT)
            else
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply {
                    marginStart = resources.dpToPx(16f)
                    topMargin = resources.dpToPx(16f)
                    marginEnd = resources.dpToPx(28f)
                    bottomMargin = resources.dpToPx(60f)
                },
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(placement)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(placement)
        super.onDetachedFromWindow()
    }

    fun showMenu() = showSponsorBlockMenu(this)

    fun markSegment() {
        if (!VideoSettings.sbCreateNewSegment.value) return showMenu()
        openPanel()
        draft.mark()
    }

    fun openPanel() {
        if (panel != null) return
        val bounds = LayoutParams(dp(344f), LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        panel = SegmentPanel(context, draft, ::closePanel).also { (parent as ViewGroup).addView(it, bounds) }
    }

    fun refreshPanel() {
        panel?.refresh()
    }

    private fun closePanel() {
        panel?.let((parent as ViewGroup)::removeView)
        panel = null
    }

    fun alignTo(player: View) {
        val parentView = parent as? View ?: return
        if (player.width == 0 || player.height == 0) return
        val position = IntArray(2)
        val parentPosition = IntArray(2)
        player.getLocationOnScreen(position)
        parentView.getLocationOnScreen(parentPosition)
        val bounds = layoutParams
        if (bounds.width != player.width || bounds.height != player.height) {
            bounds.width = player.width
            bounds.height = player.height
            layoutParams = bounds
        }
        translationX = (position[0] - parentPosition[0]).toFloat()
        translationY = (position[1] - parentPosition[1]).toFloat()
    }

    fun update(segment: Segment?, active: Boolean) {
        val playerVisible = PlayerType.current.isMaximizedOrFullscreen
        if (!active || !playerVisible) {
            removeCallbacks(dismiss)
            buttonState = ButtonState.Hidden
            skip.visibility = GONE
            if (!playerVisible) closePanel()
            return
        }
        if (buttonState is ButtonState.Undo) return
        if (segment == null) {
            buttonState = ButtonState.Hidden
            skip.visibility = GONE
            return
        }
        val shown =
            (buttonState as? ButtonState.Skipping)?.takeIf { it.segment === segment }
                ?: ButtonState.Skipping(segment, SystemClock.elapsedRealtime())
        buttonState = shown
        val hide =
            VideoSettings.sbAutoHideSkipButton.value &&
                SystemClock.elapsedRealtime() - shown.shownAt > autoHideTime
        skip.visibility = if (hide) GONE else VISIBLE
        skip.text =
            when {
                VideoSettings.sbCompactSkipButton.value -> YouTubeStrings.sponsorblockSkip
                segment.isHighlight -> YouTubeStrings.sponsorblockJumpToHighlight
                else ->
                    YouTubeStrings.sponsorblockSkipCategory(
                        segment.category.title.lowercase(Locale.getDefault())
                    )
            }
        styleButton()
        skip.setOnClickListener { SponsorBlockSkips.skip(segment) }
    }

    fun offerUndo(segment: Segment, time: Long, skippedTo: Long) {
        if (!VideoSettings.sbUndoSkipButton.value || !PlayerType.current.isMaximizedOrFullscreen) return
        buttonState =
            ButtonState.Undo(
                buttonState as? ButtonState.Skipping ?: (buttonState as? ButtonState.Undo)?.previous
            )
        removeCallbacks(dismiss)
        skip.text = YouTubeStrings.sponsorblockUndoSkip
        skip.visibility = VISIBLE
        styleButton()
        skip.setOnClickListener {
            SponsorBlockSkips.undo(segment, time, skippedTo)
            dismiss.run()
        }
        postDelayed(dismiss, autoHideTime)
    }

    private val autoHideTime: Long
        get() =
            VideoSettings.sbAutoHideSkipButtonDuration.value.toLongOrNull()?.coerceIn(1000L, 15000L)
                ?: 4000

    private fun styleButton() {
        val compact = VideoSettings.sbCompactSkipButton.value
        skip.background =
            GradientDrawable().apply {
                setColor(0xDD222222.toInt())
                cornerRadius =
                    if (VideoSettings.sbSquareLayout.value) 0f else resources.dpToPx(24f).toFloat()
            }
        skip.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (compact) 12f else 14f)
        val horizontal = resources.dpToPx(if (compact) 12f else 16f)
        val vertical = resources.dpToPx(if (compact) 6f else 10f)
        skip.setPadding(horizontal, vertical, horizontal, vertical)
    }
}
