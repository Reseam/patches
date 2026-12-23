// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtube.playback.PlayingVideo.Report

private const val ANSWER_MILLISECONDS = 1_500L
private const val SEEK_MILLISECONDS = 2_000L

// Before a new video starts, the app pauses the one before and resumes it for a moment.
internal const val SETTLE_MILLISECONDS = 100L

// A video whose first report is this early has just begun.
private const val BEGINNING_MILLISECONDS = 2_000L

// The player stalls when seeking to the very end, instead of moving on.
private const val LAST_MOMENT_MILLISECONDS = 1_000L

/** The app's own player, from the moment it falls silent for a song or video. */
internal class PhoneSide(private val silentSince: Long) {
    private var lastReport = PlayingVideo.report

    /** Where the video fell silent. The phone plays on until it pauses, which nobody hears. */
    var start = lastReport?.let { if (PlayingVideo.started) it.time + silentSince - it.clock else it.time } ?: 0
        private set

    private var started = PlayingVideo.started
    private var switchedAt = silentSince - SETTLE_MILLISECONDS
    private val side = Side(ANSWER_MILLISECONDS, PlayingVideo.started, start)

    fun position(now: Long): Long = side.position(now)

    fun isPlaced(now: Long): Boolean = side.isPlaced(now)

    fun wasSwitched(now: Long): Boolean = now - switchedAt >= SETTLE_MILLISECONDS && side.wasSwitched(started, now)

    /** Takes over what the player reports, and returns whether the user moved it, to [start]. */
    fun update(now: Long): Boolean {
        val moved = PlayingVideo.report?.takeIf { it != lastReport }?.let(::take) ?: false
        if (started != PlayingVideo.started) {
            started = PlayingVideo.started
            switchedAt = now
        }
        side.setRunning(started, now)
        return moved
    }

    private fun take(report: Report): Boolean {
        val last = lastReport
        lastReport = report
        // The app repeats a report when the screen turns on, though it has played on since.
        if (side.running && report.time == last?.time) return false
        val moved = side.report(report.time, report.clock, PlayingVideo.speed)
        when {
            last == null -> start = if (report.time < BEGINNING_MILLISECONDS) 0 else report.time - (report.clock - silentSince)
            moved -> start = report.time
        }
        return moved
    }

    fun switchTo(play: Boolean, now: Long) {
        if (side.switchTo(play, now)) if (play) PlayingVideo.play() else PlayingVideo.pause()
    }

    fun seek(position: Long, now: Long) {
        val target = if (PlayingVideo.length > 0) position.coerceAtMost(PlayingVideo.length - LAST_MOMENT_MILLISECONDS) else position
        PlayingVideo.seek(target)
        side.moveTo(target, now, SEEK_MILLISECONDS)
    }

    /** Takes where it is now as where it was put. */
    fun settle(now: Long) = side.moveTo(position(now), now, 0)
}
