// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import java.util.WeakHashMap
import kotlin.math.ceil
import kotlin.math.pow

// Sent by AudioManager for every stream volume change; the constants are hidden from the SDK.
private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
private const val EXTRA_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
private const val EXTRA_VOLUME = "android.media.EXTRA_VOLUME_STREAM_VALUE"

/**
 * Plays the app's audio below the stream volume, for volume steps finer than the stream's. The app's own track
 * volume, which it sets for ducking and loudness, is kept and scaled.
 */
internal object FineVolume {
    private val requested = WeakHashMap<AudioTrack, Float>()

    // The stream index the gain was chosen for; a volume change to any other index ends it.
    @Volatile private var index = -1

    @Volatile
    var gain = 1f
        private set(value) {
            if (field == value) return
            field = value
            synchronized(requested) { requested.toList() }.forEach { (track, volume) -> track.setVolume(volume * value) }
        }

    fun set(streamIndex: Int, value: Float) {
        index = streamIndex
        gain = value
    }

    fun reset() = set(-1, 1f)

    private var registered = false

    @Synchronized
    fun register(context: Context) {
        if (registered) return
        registered = true
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.getIntExtra(EXTRA_STREAM_TYPE, -1) != AudioManager.STREAM_MUSIC) return
                if (intent.getIntExtra(EXTRA_VOLUME, index) != index) reset()
            }
        }
        val filter = IntentFilter(VOLUME_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        else context.registerReceiver(receiver, filter)
        context.getSystemService(AudioManager::class.java).registerAudioDeviceCallback(deviceChange, null)
    }

    // Each output has its own stream volume, so a gain chosen on one would only make the next one quieter.
    private val deviceChange = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = reset()

        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = reset()
    }

    fun attach(track: AudioTrack) {
        synchronized(requested) { requested.getOrPut(track) { 1f } }
        if (gain != 1f) track.setVolume(gain)
    }

    fun setVolume(track: AudioTrack, volume: Float): Int {
        synchronized(requested) { requested[track] = volume }
        return track.setVolume(volume * gain)
    }

    /** The stream index at or above [level] and the gain that brings it down to [level]. */
    fun split(audio: AudioManager, level: Float, min: Int): Pair<Int, Float> {
        val index = ceil(level).toInt().coerceAtLeast(min)
        if (level >= index) return index to 1f
        if (index == 0) return 0 to 1f
        return index to between(audio, index, level - (index - 1))
    }

    // Stream indices follow the device's volume curve, so the fraction is taken in decibels between them.
    private fun between(audio: AudioManager, index: Int, fraction: Float): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return (index - 1 + fraction) / index
        val device = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        val upper = audio.getStreamVolumeDb(AudioManager.STREAM_MUSIC, index, device)
        val lower = audio.getStreamVolumeDb(AudioManager.STREAM_MUSIC, index - 1, device)
        if (!upper.isFinite()) return 1f
        if (!lower.isFinite()) return fraction
        return 10f.pow((lower + (upper - lower) * fraction - upper) / 20)
    }
}
