// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.quality

import android.content.Context
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import app.reseam.bundle.Logger
import app.reseam.bundle.appString
import app.reseam.youtube.controls.SheetChoice
import app.reseam.youtube.controls.adjustBrightness
import app.reseam.youtube.controls.foregroundColor
import app.reseam.youtube.controls.sheetIcon
import app.reseam.youtube.controls.showChoiceSheet
import app.reseam.youtube.core.debug
import app.reseam.youtube.video.VideoQuality

private data class QualityChoice(val quality: VideoQuality.Option, val label: String)

internal fun showQualitySheet(context: Context) {
    val qualities = VideoQuality.available
    val current = VideoQuality.current
    if (qualities == null || current == null || qualities.size < 2) {
        Logger.debug { "No qualities to show yet" }
        return
    }
    val choices =
        qualities
            .filterNotNull()
            .filter {
                it.patch_getResolution() != VideoQuality.AUTOMATIC
            }
            .map {
                QualityChoice(
                    it,
                    checkNotNull(it.patch_getQualityName()) { "YouTube quality has no name" },
                )
            }
    val selected = choices.indexOfLast { it.label == current.patch_getQualityName() }

    val foreground = foregroundColor(context)
    val dimmed = adjustBrightness(context, foreground, 1.6f, 0.6f)
    val title =
        SpannableStringBuilder().apply {
            appendColored(context.appString("video_quality_quick_menu_title"), foreground)
            append("   ")
            appendColored(context.appString("video_quality_title_seperator"), dimmed)
            append("   ")
            appendColored(current.patch_getQualityName(), dimmed)
        }
    showChoiceSheet(
        context,
        title,
        choices.mapIndexed { index, (quality, label) ->
            SheetChoice(label, if (index == selected) sheetIcon(context, "quantum_ic_check_white_24") else null) {
                userChangedQuality(quality.patch_getResolution())
                VideoQuality.change(quality)
            }
        },
    )
}

private fun SpannableStringBuilder.appendColored(text: String?, color: Int) {
    val start = length
    append(text)
    setSpan(ForegroundColorSpan(color), start, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
}
