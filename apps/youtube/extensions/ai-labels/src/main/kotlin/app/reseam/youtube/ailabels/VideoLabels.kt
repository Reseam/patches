// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoLabels")

package app.reseam.youtube.ailabels

import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.ClickableSpan
import android.view.View
import app.reseam.ailabels.TranscriptLabel
import app.reseam.ailabels.labelsEnabled
import app.reseam.ailabels.transcriptLabel
import app.reseam.ailabels.transcriptLabelChange
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.valueOrRenderLater
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicReference

private const val ICON = "yt_outline_subtitles_black_24"

@Volatile private var label: TranscriptLabel? = null
private val labelChange = AtomicReference<CompletableFuture<Unit>?>()

/** Labels the open video under its title. */
@Export
class VideoLabelsFilter : Filter() {
    init {
        listOf("video_action_bar", "compactify_video_action_bar").forEach { bar ->
            addTreeRewrite(bar) { tree -> tree.also { if (labelsEnabled) WatchPages.rememberVideo(it) } }
        }
        addTreeRewrite(TitleBlock.TREE) { if (labelsEnabled) withLabel(it) else it }
    }
}

private fun withLabel(titleBlock: ByteArray): ByteArray {
    val videoId = TitleBlock.tracking(titleBlock)?.let(WatchPages::videoId)?.valueOrRenderLater() ?: return titleBlock
    val transcript = transcripts[videoId] ?: return titleBlock
    val change = transcriptLabelChange(transcript)
    labelChange.getAndSet(change)?.cancel(false)
    change.valueOrRenderLater()
    label = transcriptLabel(transcript)
    return label?.let { TitleBlock.withBadge(titleBlock, ICON, it.text) } ?: titleBlock
}

/** Makes the label's text react to taps, as YouTube's badges do not. */
@Export
fun titleText(path: StringBuilder?, text: CharSequence): CharSequence {
    val shown = label?.takeIf { path != null && TitleBlock.isBadge(path) && it.text == text.toString() } ?: return text
    return SpannableString(text).apply { setSpan(LabelLink(shown), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
}

private class LabelLink(private val label: TranscriptLabel) : ClickableSpan() {
    override fun onClick(view: View) {
        YouTubeContext.mainActivity?.let(label.onTap)
    }

    override fun updateDrawState(paint: TextPaint) = Unit
}
