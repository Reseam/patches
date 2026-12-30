// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.twitch.embeddedads

import app.reseam.bundle.Logger
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.concurrent.thread

// Finding a recording takes three requests, too long for the first poll of a break.
private const val FIND_MILLIS = 10_000L

// The newest segment can run out before Twitch lists the next one, so the player starts one earlier.
private const val START_SEGMENTS = 2

/** The video Twitch records of [channel]'s broadcast while it is live. It runs seconds behind the stream and never has stitched ads. */
internal class LiveRecording(private val channel: String, private val usherUrl: String) {
    private class Start(val segment: Int, val number: Int)

    private var search: FutureTask<List<Variant>>? = null
    private var start: Start? = null

    val isPlaying
        get() = start != null

    /** Looks for the recording in the background, unless an earlier call already did. */
    fun find() {
        if (search != null) return
        search = FutureTask { variants(System.currentTimeMillis() + FIND_MILLIS) }.also { thread(isDaemon = true, name = "reseam-live-recording") { it.run() } }
    }

    /** The recording's newest segments as a live playlist for [variant] that continues at [nextNumber], or null when there is none before [deadline]. */
    fun playlist(variant: Variant, nextNumber: Int, deadline: Long): String? {
        find()
        val url = closest(found(deadline), variant)?.url ?: return null
        val recording = fetchText(url, deadline)?.let { Recording(it, url) } ?: return null
        // A streamer who reconnects starts a new recording.
        if (recording.ended) {
            search = null
            return null
        }
        val from = start ?: startAt(recording, nextNumber)
        return recording.liveFrom(from.segment, from.number)
    }

    private fun startAt(recording: Recording, nextNumber: Int): Start {
        Logger.info { "Embedded ads: $channel plays its recording during an ad break" }
        return Start(maxOf(0, recording.size - START_SEGMENTS), nextNumber).also { start = it }
    }

    /** Ends the break. A recording that was not found is looked for again before the next one. */
    fun leave() {
        start = null
        if (search?.isDone == true && found(0).isEmpty()) search = null
    }

    private fun found(deadline: Long): List<Variant> =
        try {
            search?.get(maxOf(0, deadline - System.currentTimeMillis()), TimeUnit.MILLISECONDS).orEmpty()
        } catch (_: TimeoutException) {
            emptyList()
        }

    private fun variants(deadline: Long): List<Variant> {
        val videoId = fetchRecordingId(channel, deadline) ?: return emptyList()
        val token = fetchRecordingToken(videoId, deadline) ?: return emptyList()
        return fetchText(recordingUrl(usherUrl, videoId, token), deadline)?.let(::variantsOf).orEmpty()
    }
}
