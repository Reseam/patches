// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.audio

import android.media.AudioTrack
import app.reseam.runtime.Export
import java.util.WeakHashMap

/**
 * Every audio track the app starts. The app's own track volume, which it sets for ducking and loudness, is kept and
 * scaled by what patches add to it.
 */
object AudioTracks {
    private val requested = WeakHashMap<AudioTrack, Float>()

    @Volatile
    var gain = 1f
        set(value) {
            if (field == value) return
            field = value
            applyVolumes()
        }

    @Volatile
    var silent = false
        private set

    fun silence() {
        silent = true
        applyVolumes()
    }

    fun endSilence() {
        endSilenceAtNextStart()
        applyVolumes()
    }

    /** Leaves the tracks that play now silent, for when they are about to pause. */
    fun endSilenceAtNextStart() {
        silent = false
    }

    @Export
    @JvmStatic
    fun play(track: AudioTrack) {
        track.setVolume(volume(synchronized(requested) { requested.getOrPut(track) { 1f } }))
        onStart(track)
        track.play()
    }

    @Export
    @JvmStatic
    fun setVolume(track: AudioTrack, volume: Float): Int {
        synchronized(requested) { requested[track] = volume }
        return track.setVolume(volume(volume))
    }

    // The patch emits this body.
    @Export @JvmStatic private external fun onStart(track: AudioTrack)

    private fun volume(requested: Float) = if (silent) 0f else requested * gain

    private fun applyVolumes() =
        synchronized(requested) { requested.toList() }.forEach { (track, volume) -> track.setVolume(volume(volume)) }
}
