// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.playback

import android.media.AudioTrack
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * The end of a song. [keep] takes its audio as fast as the app decodes it, and it plays on over [track] at its own pace,
 * also after the app moved on to the next song.
 */
internal class EndingSong(
    val track: AudioTrack,
    val playback: String,
    val length: Long,
    val fade: Long,
    private val onEnd: (EndingSong) -> Unit,
) {
    private val writer = Executors.newSingleThreadScheduledExecutor()

    var complete = false
        private set

    // Refusing audio while paused keeps the app from ending the song before it resumes.
    fun keep(audio: ByteBuffer, size: Int): Int {
        if (track.playState != AudioTrack.PLAYSTATE_PLAYING) return 0
        val bytes = ByteArray(size)
        audio.get(bytes)
        writer.execute { play(ByteBuffer.wrap(bytes)) }
        return size
    }

    // A paused track takes no audio, also not from a blocking write.
    private fun play(audio: ByteBuffer) {
        while (audio.hasRemaining()) {
            val written = track.write(audio, audio.remaining(), AudioTrack.WRITE_BLOCKING)
            if (written < 0) return
            if (written == 0) Thread.sleep(20)
        }
    }

    /** All audio of the song is here. The track is released once it has played. */
    fun finish() {
        complete = true
        writer.execute {
            track.stop()
            writer.schedule(::end, track.bufferSizeInFrames * 1000L / track.sampleRate, TimeUnit.MILLISECONDS)
        }
    }

    private fun end() {
        track.release()
        writer.shutdown()
        onEnd(this)
    }

    /** Stops here. Until the song is complete the track is still the app's to release. */
    fun drop() {
        writer.shutdownNow()
        if (!complete) return
        track.pause()
        track.flush()
        track.release()
    }
}
