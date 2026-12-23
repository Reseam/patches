// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Crossfade")

package app.reseam.youtubemusic.playback

import android.media.AudioTrack
import android.media.VolumeShaper
import android.os.Build
import app.reseam.bundle.Logger
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.audio.AudioTracks
import app.reseam.youtube.core.debug
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import java.nio.ByteBuffer

// From decoding the rest of a song to the first audio of the next one.
private const val CHANGE_MILLISECONDS = 3_000L

// The player stalls when seeking to the very end, instead of moving on to the next song.
private const val LAST_MOMENT_MILLISECONDS = 250L

private val main = mainThreadHandler()

private val lock = Any()
private var playback: String? = null
private var current: AudioTrack? = null
private var ending: EndingSong? = null
private var next: AudioTrack? = null

// A collected shaper stops shaping.
private val shapers = mutableListOf<VolumeShaper>()

private val muted: VolumeShaper.Configuration.Builder
    get() =
        VolumeShaper.Configuration.Builder()
            .setInterpolatorType(VolumeShaper.Configuration.INTERPOLATOR_TYPE_LINEAR)
            .setCurve(floatArrayOf(0f, .99f, 1f), floatArrayOf(0f, 0f, 1f))

// Together these two keep the loudness level while the songs overlap.
private val rising: VolumeShaper.Configuration.Builder
    get() = VolumeShaper.Configuration.Builder(VolumeShaper.Configuration.SINE_RAMP)

private val falling: VolumeShaper.Configuration.Builder
    get() = rising.reflectTimes()

@Export
fun setPlayback(cpn: String?) = synchronized(lock) { playback = cpn }

/** Takes over the song's end once it is near, so the app can move on while it still plays. */
@Export
fun setTime(time: Long, windowStart: Long, windowEnd: Long, cpn: String?): Unit = synchronized(lock) {
    val fade = YouTubeMusicSettings.crossfade.value.toLong() * 1000
    val track = current
    val length = windowEnd - windowStart
    if (fade == 0L || AudioTracks.silent || cpn == null || cpn != playback || ending != null || track == null) return
    if (length < 2 * (fade + CHANGE_MILLISECONDS)) return
    if (length - time !in CHANGE_MILLISECONDS..fade + CHANGE_MILLISECONDS) return
    if (track.playState != AudioTrack.PLAYSTATE_PLAYING || track.isOffloaded) return
    ending = EndingSong(track, cpn, length, fade, ::onEnd)
}

@Export
fun write(track: AudioTrack, audio: ByteBuffer, size: Int, mode: Int): Int = synchronized(lock) {
    val song = ending
    if (track === song?.track) return song.keep(audio, size)
    if (track !== current) {
        current = track
        if (song?.complete == true) follow(song, track)
    }
    return track.write(audio, size, mode)
}

// The app stops a track when it wrote the last audio of the song.
@Export
fun stop(track: AudioTrack): Unit = synchronized(lock) {
    val song = ending
    if (track !== song?.track) return track.stop()
    song.finish()
    Logger.debug { "The end of ${song.playback} plays on" }
    main.post { moveOn(song) }
}

@Export
fun pause(track: AudioTrack) = synchronized(lock) { if (!playsOn(track)) track.pause() }

@Export
fun flush(track: AudioTrack) = synchronized(lock) { if (!playsOn(track)) track.flush() }

@Export
fun release(track: AudioTrack): Unit = synchronized(lock) {
    if (playsOn(track)) return
    if (track === ending?.track) drop()
    track.release()
}

private fun moveOn(song: EndingSong) {
    if (PlayingVideo.playback == song.playback) PlayingVideo.seek(song.length - LAST_MOMENT_MILLISECONDS)
}

// After the seek the app still plays the song's last moment, which the ending song plays too.
private fun follow(song: EndingSong, track: AudioTrack) {
    if (playback == song.playback) return shape(track, muted, 2 * LAST_MOMENT_MILLISECONDS)
    next = track
    shape(track, rising, song.fade)
    shape(song.track, falling, song.fade)
}

private fun shape(track: AudioTrack, curve: VolumeShaper.Configuration.Builder, duration: Long) {
    val shaper = track.createVolumeShaper(curve.setDuration(duration).build())
    shaper.apply(VolumeShaper.Operation.PLAY)
    shapers += shaper
}

/** Whether [track] is an ended song's, which the app no longer controls. Pausing or leaving the next song also ends that one. */
private fun playsOn(track: AudioTrack): Boolean {
    if (track === next) drop()
    return ending?.complete == true && track === ending?.track
}

private fun drop() {
    ending?.drop()
    clear()
}

private fun onEnd(song: EndingSong) = synchronized(lock) { if (song === ending) clear() }

private fun clear() {
    ending = null
    next = null
    shapers.clear()
}

private val AudioTrack.isOffloaded: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isOffloadedPlayback
