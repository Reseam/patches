// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SponsorBlock")

package app.reseam.youtubemusic.sponsorblock

import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtube.sponsorblock.common.Segment
import app.reseam.youtube.sponsorblock.common.SegmentSession
import app.reseam.youtube.sponsorblock.common.fetchSponsorBlockSegments
import app.reseam.youtube.sponsorblock.common.isTooShort
import app.reseam.youtube.sponsorblock.common.reportSponsorBlockSkip
import app.reseam.youtube.sponsorblock.common.segmentSkipEnd
import app.reseam.youtubecommon.settings.SponsorBlockSettings

private val main = mainThreadHandler()

// A highlight only offers a jump to it, which needs the skip button YouTube Music lacks.
private val categories = Segment.Category.entries - Segment.Category.HIGHLIGHT
private val session = SegmentSession({ fetchSponsorBlockSegments(it, categories) }, ::check)
private var playback = ""
private val skipped = mutableSetOf<String>()
private val checkTask = Runnable(::check)

@Export fun initialize() = PlayingVideo.observe(::update)

private fun update() {
    if (!SponsorBlockSettings.sbEnabled.value) return
    if (playback != PlayingVideo.playback) {
        playback = PlayingVideo.playback
        skipped.clear()
    }
    if (session.open(PlayingVideo.videoId)) session.load()
    check()
}

private fun check() {
    main.removeCallbacks(checkTask)
    val now = PlayingVideo.time ?: return
    val skippable = session.segments.filter { it.skippable }
    val current = skippable.firstOrNull { now >= it.start && now < it.end }
    if (current != null) return skip(current, now)
    val next = skippable.firstOrNull { it.start > now } ?: return
    PlayingVideo.delayUntil(next.start)?.let { main.postDelayed(checkTask, it) }
}

// The skip button and seekbar YouTube offers for the other behaviors don't exist here, so their
// segments play. A segment set to skip once plays when the listener seeks back into it, until the
// song is played again.
private val Segment.skippable: Boolean
    get() =
        !isTooShort &&
            when (category.mode) {
                "skip" -> true
                "skip-once" -> uuid !in skipped
                else -> false
            }

private fun skip(segment: Segment, now: Long) {
    val end = segmentSkipEnd(session.segments, segment.end) { it.skippable }
    // The player stalls when seeking to the very end, instead of moving on to the next song.
    val length = PlayingVideo.length
    val target = if (length > 0) minOf(end, length - 250) else end
    if (target <= now || !PlayingVideo.seek(target)) return
    reportSponsorBlockSkip(segment, target - now, segment.uuid !in skipped)
    session.segments.filter { it.skippable && it.start < target && it.end > now }.mapTo(skipped) {
        it.uuid
    }
}
