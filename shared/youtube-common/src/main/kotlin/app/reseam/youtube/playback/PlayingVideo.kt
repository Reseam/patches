// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.playback

import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import java.lang.ref.WeakReference

private const val SEEK_MILLISECONDS = 1000L
private const val REPORT_MILLISECONDS = 1000L

/** The song or video that plays. Only touched on the main thread; the player reports from its own threads. */
object PlayingVideo {
    private val main = mainThreadHandler()
    private val observers = mutableListOf<() -> Unit>()
    private val position = PlaybackPosition()
    private var player = WeakReference<Any>(null)
    private var session = WeakReference<MediaSession>(null)
    private var reported = false
    private var seek: Seek? = null
    private var playing = true

    var follows: () -> Boolean = { true }

    var videoId = ""
        private set

    /** The client playback nonce. Progress reports carry it too, so an ad's or an earlier video's can be told apart. */
    var playback = ""
        private set

    var length = 0L
        private set

    var speed = 1f
        private set

    /** Whether the video is meant to play, which it also is while it loads. */
    var started = false
        private set

    /** What the app tells Android about the video, null until it has. */
    var details: Details? = null
        private set

    val time: Long?
        get() = if (reported) position.estimate(playing, speed) else null

    /** Where the player last reported the video to be, and when, null until it has. */
    val report: Report?
        get() = if (reported) Report(position.time, position.clock) else null

    fun observe(observer: () -> Unit) {
        observers += observer
    }

    /** Real time until the video gets to [target], null when the player reports again before that. */
    fun delayUntil(target: Long): Long? =
        time?.let { playbackDelay(it, target, speed) }?.takeIf { playing && it < REPORT_MILLISECONDS }

    fun seek(target: Long): Boolean {
        val from = time ?: return false
        val instance = player.get() ?: return false
        if (!seekTo(instance, target)) return false
        val clock = SystemClock.elapsedRealtime()
        seek = Seek(from, target, clock)
        position.sample(target, clock)
        return true
    }

    fun play() = controls?.play()

    fun pause() = controls?.pause()

    fun skipToNext() = controls?.skipToNext()

    private val controls
        get() = session.get()?.controller?.transportControls

    // The patch emits this body.
    @Export @JvmStatic private external fun seekTo(player: Any, time: Long): Boolean

    @Export
    @JvmStatic
    fun setPlayer(instance: Any) {
        main.post { player = WeakReference(instance) }
    }

    @Export
    @JvmStatic
    fun setVideo(id: String?, cpn: String?) {
        if (id.isNullOrEmpty() || cpn.isNullOrEmpty()) return
        main.post {
            if (!follows()) return@post
            if (cpn != playback) {
                playback = cpn
                details = null
                reported = false
                length = 0
                seek = null
            }
            videoId = id
            changed()
        }
    }

    // Progress reports stop while paused, without saying so.
    @Export
    @JvmStatic
    fun setPlaybackState(current: MediaSession, state: PlaybackState) {
        main.post {
            session = WeakReference(current)
            playing = state.state == PlaybackState.STATE_PLAYING
            started =
                when (state.state) {
                    PlaybackState.STATE_PLAYING -> true
                    PlaybackState.STATE_NONE, PlaybackState.STATE_STOPPED, PlaybackState.STATE_PAUSED, PlaybackState.STATE_ERROR -> false
                    else -> started
                }
            if (state.playbackSpeed > 0) speed = state.playbackSpeed
            changed()
        }
    }

    @Export
    @JvmStatic
    fun setMetadata(current: MediaMetadata?) {
        main.post {
            details = current?.let {
                Details(
                    it.getString(MediaMetadata.METADATA_KEY_TITLE),
                    it.getString(MediaMetadata.METADATA_KEY_ARTIST),
                    it.getLong(MediaMetadata.METADATA_KEY_DURATION),
                )
            }
            changed()
        }
    }

    @Export
    @JvmStatic
    fun setVideoTime(time: Long, windowStart: Long, windowEnd: Long, cpn: String?) {
        // Not when the main thread gets to it, which can be late.
        val clock = SystemClock.elapsedRealtime()
        main.post {
            if (cpn != playback) return@post
            length = windowEnd - windowStart
            if (seek?.isAfter(time, clock) == true) return@post
            seek = null
            position.sample(time, clock)
            reported = true
            changed()
        }
    }

    class Details(val title: String?, val artist: String?, val length: Long)

    data class Report(val time: Long, val clock: Long)

    private fun changed() = observers.forEach { it() }

    private class Seek(private val from: Long, private val target: Long, private val clock: Long) {
        // Reports queued before a seek arrive after it.
        fun isAfter(time: Long, now: Long) =
            now - clock < SEEK_MILLISECONDS && if (target > from) time < target else time > (from + target) / 2
    }
}
