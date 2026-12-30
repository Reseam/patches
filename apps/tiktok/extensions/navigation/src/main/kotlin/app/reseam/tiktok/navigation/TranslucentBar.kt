// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("TranslucentBar")

package app.reseam.tiktok.navigation

import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import app.reseam.runtime.Export
import com.ss.android.ugc.aweme.experiment.FeedAdaptionMultiContainerSettingsConfig

// Dark enough for the white icons and labels to stay readable over a white video.
private const val TINT_TOP = 0x991A1A1A.toInt()
private const val TINT_BOTTOM = 0x99000000.toInt()
private const val EDGE = 0x3DFFFFFF

private const val SIDE_GAP_DP = 8
private const val VERTICAL_GAP_DP = 3
private const val CORNER_DP = 28

// Bits for the parts of the screen a container leaves out.
private const val NOTHING = 0
private const val STATUS_BAR = 1

// What a 9:16 video loses of its width to fill a 21:9 screen.
private const val MAX_CROP = 0.22f

/** Draws a floating, tinted shape with a light edge behind the tabs of the [bar]. */
@Export
fun show(bar: View) {
    val density = bar.resources.displayMetrics.density
    fun dp(value: Int) = (value * density).toInt()
    val tint = intArrayOf(TINT_TOP, TINT_BOTTOM)
    val shape =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, tint).apply {
            cornerRadius = CORNER_DP * density
            setStroke(dp(1), EDGE)
        }
    val sideGap = dp(SIDE_GAP_DP)
    val verticalGap = dp(VERTICAL_GAP_DP)
    bar.background =
        LayerDrawable(arrayOf(shape)).apply {
            setLayerInset(0, sideGap, verticalGap, sideGap, verticalGap)
        }
}

/** How much of its sides a video may lose, at least enough to fill the screen under the bar. */
@Export fun cropLimit(limit: Float): Float = maxOf(limit, MAX_CROP)

/**
 * TikTok's containers for a video, all reaching down to the bottom of the screen. None may start
 * below the top tabs either: on a tall screen a 9:16 video always gets the shortest container, and
 * would have a black band above it.
 */
@Export
fun fitVideosUnderBar(
    rules: FeedAdaptionMultiContainerSettingsConfig
): FeedAdaptionMultiContainerSettingsConfig =
    with(rules) {
        val bottoms = multi_container_bottom_type_list.map { NOTHING }
        FeedAdaptionMultiContainerSettingsConfig(
            smallest_container_trans_top_by_bottom_tab,
            multi_container_top_type_list.map(::belowStatusBar),
            bottoms,
            multi_container_top_type_list_small.map(::belowStatusBar),
            bottoms,
            multi_container_width_threshold.map(::cropLimit),
            multi_container_align_type_list,
            multi_containers_between_threshold_default,
            multi_containers_between_threshold_text,
            multi_containers_top_black_rate_list,
        )
    }

private fun belowStatusBar(top: Int): Int = top and STATUS_BAR
