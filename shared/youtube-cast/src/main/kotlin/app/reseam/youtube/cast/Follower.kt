// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import android.os.SystemClock
import app.reseam.youtube.playback.PlayingVideo
import kotlin.math.abs

private const val DRIFT_MILLISECONDS = 1_000L
private const val END_MILLISECONDS = 5_000L

/**
 * Keeps a device in step with the phone's player, which stays in charge and plays along without sound. What the user
 * does on one side is done on the other too, and the reports that follow from it are not taken for the user. Runs on
 * one thread, and wants [check] called about every second.
 */
internal class Follower(
    receiver: CastReceiver,
    private val fetch: (videoId: String, done: (CastMedia?) -> Unit) -> Unit,
    private val setAudible: (Boolean) -> Unit,
) {
    enum class State { EMPTY, LOADING, PLAYING, PAUSED, ON_PHONE }

    private val device = DeviceSide(receiver)
    private var phone = PhoneSide(SystemClock.elapsedRealtime())
    private var playback = ""
    private var media: CastMedia? = null
    private var playing = PlayingVideo.started

    // The phone waits from the start of a video until the device plays it, and while the device buffers.
    private var waiting = false
    private var seekOnceLoaded: Long? = null

    // The device has let go of the video, at its end or because someone stopped it there.
    private var ended = false

    val state: State
        get() =
            when {
                playback.isEmpty() -> State.EMPTY
                waiting -> State.LOADING
                media == null -> State.ON_PHONE
                playing -> State.PLAYING
                else -> State.PAUSED
            }

    fun phoneChanged() {
        val now = SystemClock.elapsedRealtime()
        if (PlayingVideo.playback != playback) return follow(now)
        if (phone.update(now)) seekDevice(phone.start, now)
        check()
    }

    /** Takes a [status] that arrived [at] this time, which can be a while ago when the thread was busy. */
    fun deviceReported(status: ReceiverStatus, at: Long) {
        val media = media ?: return
        if (status.media != media.id && status.media != null) return
        val now = SystemClock.elapsedRealtime()
        if (status.failed) return playHere()
        when (status.state) {
            ReceiverState.LOADING -> waiting = true
            ReceiverState.IDLE -> if (!device.isLoading && !ended) end(now)
            ReceiverState.PLAYING,
            ReceiverState.PAUSED -> {
                if (device.isStale(status, at)) return
                if (device.take(status, at)) phone.seek(device.position(now), now)
                if (waiting) arrive(now)
            }
        }
        check()
    }

    fun check() {
        val media = media ?: return
        val now = SystemClock.elapsedRealtime()
        if (device.isOverdue(now)) {
            device.leave(now)
            return playHere()
        }
        if (phone.wasSwitched(now)) playing = PlayingVideo.started
        else if (!waiting && !ended && device.wasSwitched(now)) playing = device.isPlaying
        if (device.switchTo(playing, now)) tellDevice(media, now)
        phone.switchTo(playing && !waiting, now)
        align(now)
    }

    fun stop() {
        playback = ""
        media = null
    }

    private fun follow(now: Long) {
        // A new song or video starts by itself, also after a paused one.
        if (playback.isNotEmpty()) playing = true
        if (media != null && !ended) device.leave(now)
        playback = PlayingVideo.playback
        media = null
        waiting = true
        ended = false
        seekOnceLoaded = null
        phone = PhoneSide(now)
        setAudible(false)
        phone.switchTo(play = false, now)
        val followed = playback
        fetch(PlayingVideo.videoId) { result ->
            if (playback != followed) return@fetch
            if (result == null) playHere() else load(result, phone.start, SystemClock.elapsedRealtime())
        }
    }

    private fun load(result: CastMedia, position: Long, now: Long) {
        media = result
        waiting = true
        ended = false
        phone.settle(now)
        device.load(result, position, playing, now)
    }

    private fun arrive(now: Long) {
        waiting = false
        device.finishLoading(now)
        seekOnceLoaded?.let { seekDevice(it, now) }
        seekOnceLoaded = null
    }

    private fun end(now: Long) {
        waiting = false
        ended = true
        // At the end the phone plays its last moments and moves on.
        if (PlayingVideo.length - phone.position(now) > END_MILLISECONDS) playing = false
        device.end(playing, now)
    }

    /** The device can't have this one, so it is heard on the phone. */
    private fun playHere() {
        media = null
        waiting = false
        setAudible(true)
        if (playing) PlayingVideo.play()
    }

    private fun tellDevice(media: CastMedia, now: Long) {
        if (!ended) device.tell(playing)
        else if (playing) load(media, phone.position(now), now)
    }

    private fun align(now: Long) {
        if (waiting || ended || !phone.isPlaced(now) || !device.isPlaced(now)) return
        val target = device.position(now)
        if (abs(target - phone.position(now)) > DRIFT_MILLISECONDS) phone.seek(target, now)
    }

    private fun seekDevice(position: Long, now: Long) {
        val media = media ?: return
        when {
            ended -> if (playing) load(media, phone.position(now), now)
            waiting -> seekOnceLoaded = position
            else -> device.seek(position, now)
        }
    }
}
