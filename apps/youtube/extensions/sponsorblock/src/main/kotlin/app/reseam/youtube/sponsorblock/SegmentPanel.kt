// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import app.reseam.youtube.controls.adjustBrightness
import app.reseam.youtube.controls.dialogBackgroundColor
import app.reseam.youtube.controls.foregroundColor
import app.reseam.youtube.controls.ripple
import app.reseam.youtube.controls.roundedBackground
import app.reseam.youtube.controls.sheetIcon
import app.reseam.youtube.controls.textButton
import app.reseam.youtube.core.dp
import app.reseam.youtube.settings.YouTubeStrings

internal class SegmentPanel(context: Context, private val draft: SponsorBlockDraft, close: () -> Unit) :
    LinearLayout(context) {
    private val surface = dialogBackgroundColor(context)
    private val container = adjustBrightness(context, surface, 0.95f, 1.115f)
    private val content = foregroundColor(context)
    private val start = timeButton { draft.markStart() }
    private val end = timeButton { draft.markEnd() }
    private val preview =
        iconButton("yt_outline_play_arrow_black_24", YouTubeStrings.sponsorblockPreview) { draft.preview() }
    private val submit = textButton(context, surface, content) { draft.submit() }

    init {
        orientation = VERTICAL
        // A video's time runs from left to right in every language.
        layoutDirection = LAYOUT_DIRECTION_LTR
        isClickable = true
        elevation = dp(6f).toFloat()
        background = roundedBackground(surface, 16f)
        setPadding(dp(8f), dp(4f), dp(8f), dp(4f))
        listOf(start, end).forEach { it.setOnLongClickListener { draft.typeTimes(); true } }
        submit.text = YouTubeStrings.sponsorblockSubmit
        addView(
            row(
                start,
                end,
                iconButton("yt_outline_x_black_24", YouTubeStrings.sponsorblockDiscard) {
                    draft.discard()
                    close()
                },
            )
        )
        addView(
            row(
                iconButton("quantum_ic_fast_rewind_white_24", YouTubeStrings.sponsorblockBackSecond) { draft.step(-1000) },
                iconButton("yt_outline_chevron_left_grey600_24", YouTubeStrings.sponsorblockBackFrame) { draft.stepFrame(-1) },
                iconButton("yt_outline_chevron_right_black_24", YouTubeStrings.sponsorblockForwardFrame) { draft.stepFrame(1) },
                iconButton("quantum_ic_fast_forward_white_24", YouTubeStrings.sponsorblockForwardSecond) { draft.step(1000) },
                preview,
                submit,
            )
        )
        refresh()
    }

    fun refresh() {
        start.showMark(YouTubeStrings.sponsorblockMarkStart, draft.start)
        end.showMark(YouTubeStrings.sponsorblockMarkEnd, draft.end)
        listOf(preview, submit).forEach {
            it.isEnabled = draft.start != null
            it.alpha = if (it.isEnabled) 1f else 0.38f
        }
    }

    private fun Button.showMark(action: String, time: Long?) {
        text = time?.let(::formatExactTime) ?: action
        contentDescription = "$action, $text".takeIf { time != null }
    }

    private fun row(vararg views: View) =
        LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            views.forEach { view ->
                addView(view, if (view is Button) LayoutParams(0, dp(40f), 1f).apply { marginEnd = dp(8f) } else LayoutParams(dp(48f), dp(48f)))
            }
        }

    private fun timeButton(click: () -> Unit) = textButton(context, content, container, click).apply { fontFeatureSettings = "tnum" }

    private fun iconButton(icon: String, description: String, click: () -> Unit) =
        ImageButton(context, null, 0).apply {
            setImageDrawable(sheetIcon(context, icon))
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = description
            background = ripple(content, mask = roundedBackground(content, 24f))
            setOnClickListener { click() }
        }
}
