// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.series

import android.app.Activity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import app.reseam.bundle.postToMainThread
import app.reseam.youtube.controls.SheetDialog
import app.reseam.youtube.controls.createContent
import app.reseam.youtube.controls.createSheetDialog
import app.reseam.youtube.controls.padAsSheetRow
import app.reseam.youtube.controls.sheetChoice
import app.reseam.youtube.controls.sheetText
import app.reseam.youtube.controls.sheetTitle
import app.reseam.youtube.controls.showChoiceSheet
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.dp
import app.reseam.youtube.navigation.Commands
import app.reseam.youtube.settings.YouTubeStrings
import kotlin.concurrent.thread

private const val SECONDARY_ALPHA = 0.7f
private const val PROGRESS_STEPS = 1000

internal class SeriesSheet(private val activity: Activity) {
    private val rows = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val dialog: SheetDialog

    init {
        val content = createContent(activity)
        content.addView(sheetTitle(activity, YouTubeStrings.series))
        content.addView(ScrollView(activity).apply { addView(rows) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        dialog = createSheetDialog(activity, content)
    }

    fun show() {
        fill()
        dialog.show()
        thread {
            FollowedSeries.refresh()
            postToMainThread(::fill)
        }
    }

    private fun fill() {
        rows.removeAllViews()
        val all = FollowedSeries.all
        if (all.isEmpty()) rows.addView(sheetText(activity, YouTubeStrings.seriesEmpty, 14f).apply { padAsSheetRow() })
        all.forEach { rows.addView(row(it)) }
    }

    private fun row(series: Series): View =
        LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            padAsSheetRow()
            background = activity.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground)).run { getDrawable(0).also { recycle() } }
            val next = series.next
            addView(sheetText(activity, series.title, 16f))
            addView(sheetText(activity, next?.let { YouTubeStrings.seriesNext(series.number(it), series.episodes.size, it.title) } ?: YouTubeStrings.seriesFinished, 14f).apply { alpha = SECONDARY_ALPHA })
            series.playing?.let { addView(progress(it), LinearLayout.LayoutParams(MATCH_PARENT, dp(3f)).apply { topMargin = dp(8f) }) }
            setOnClickListener { next?.let { play(series, it) } }
            setOnLongClickListener { change(series); true }
        }

    private fun play(series: Series, episode: Episode) {
        dialog.dismiss()
        Commands.route(
            Proto.Writer().message(Endpoints.WATCH) {
                string(Endpoints.WATCH_VIDEO_ID, episode.id)
                string(Endpoints.WATCH_PLAYLIST_ID, series.id)
                series.playing?.takeIf { it.episodeId == episode.id }?.let { float(Endpoints.WATCH_START_SECONDS, it.seconds.toFloat()) }
            }
        )
    }

    private fun change(series: Series) =
        showChoiceSheet(
            activity,
            series.title,
            listOfNotNull(
                series.next?.let { episode ->
                    choice(YouTubeStrings.seriesMarkWatched, "yt_outline_check_black_24") {
                        FollowedSeries.edit(series.id) { it.finish(episode.id) }
                    }
                },
                choice(YouTubeStrings.seriesStartOver, "quantum_ic_replay_white_24") {
                    FollowedSeries.edit(series.id) { it.copy(watched = emptySet(), playing = null) }
                },
                choice(YouTubeStrings.seriesUnfollow, "yt_outline_x_black_24") { FollowedSeries.remove(series.id) },
            ),
        )

    private fun choice(label: String, icon: String, change: () -> Unit) =
        sheetChoice(activity, label, icon) {
            change()
            fill()
        }

    private fun progress(position: Position) =
        ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = PROGRESS_STEPS
            progress = (position.seconds * PROGRESS_STEPS / position.length.coerceAtLeast(1)).toInt()
        }
}
