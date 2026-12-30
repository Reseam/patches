// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import android.content.Context
import android.net.wifi.WifiManager
import android.os.PowerManager
import android.os.SystemClock
import app.reseam.bundle.mainThreadHandler
import app.reseam.youtube.audio.AudioTracks
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.showToast
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtubecast.settings.CastStrings
import java.util.concurrent.Executors

private const val CHECK_MILLISECONDS = 1000L
private const val LOCK_TAG = "Reseam:cast"

/** The device that plays instead of the phone. Only touched on the main thread. */
internal object Casting {
    private val main = mainThreadHandler()
    private val lookups = Executors.newCachedThreadPool()
    private var session: Session? = null
    private val settledTask = Runnable { session?.follower?.check() }

    var onChange: (() -> Unit)? = null

    val device: CastDevice?
        get() = session?.receiver?.device

    val state: Follower.State?
        get() = session?.follower?.state

    /** From 0 to 1, null until the device has told. */
    val volume: Float?
        get() = session?.volume

    init {
        PlayingVideo.observe {
            session?.follower?.phoneChanged()
            onChange?.invoke()
            main.removeCallbacks(settledTask)
            main.postDelayed(settledTask, SETTLE_MILLISECONDS)
        }
    }

    fun start(device: CastDevice) {
        AudioTracks.silence()
        session = Session(device).apply { follower.phoneChanged() }
        showConnection()
        onChange?.invoke()
    }

    fun setVolume(level: Float) {
        session?.volume = level
        session?.receiver?.setVolume(level)
    }

    fun stop() {
        val ended = session ?: return
        session = null
        ended.close()
        PlayingVideo.pause()
        AudioTracks.endSilenceAtNextStart()
        showConnection()
        onChange?.invoke()
    }

    private class Session(device: CastDevice) : ReceiverListener {
        val receiver = CastReceiver(device, this)
        val follower = Follower(receiver, ::fetch, ::setAudible)
        var volume: Float? = null
        private val awake = StayAwake(YouTubeContext.applicationContext)
        private val checkTask = Runnable(::check)

        init {
            check()
        }

        override fun onStatus(status: ReceiverStatus) {
            val at = SystemClock.elapsedRealtime()
            onMain { follower.deviceReported(status, at) }
        }

        override fun onVolume(level: Float) = onMain { volume = level }

        override fun onClosed() = onMain {
            stop()
            showToast(CastStrings.castLost(receiver.device.name))
        }

        fun close() {
            main.removeCallbacks(checkTask)
            follower.stop()
            receiver.close()
            awake.close()
        }

        private fun check() {
            follower.check()
            main.postDelayed(checkTask, CHECK_MILLISECONDS)
        }

        private fun fetch(videoId: String, done: (CastMedia?) -> Unit) = lookups.execute {
            val media = castMedia(videoId)
            onMain { done(media) }
        }

        private fun setAudible(audible: Boolean) {
            if (!audible) return AudioTracks.silence()
            AudioTracks.endSilence()
            showToast(CastStrings.castNotPossible)
        }

        private fun onMain(action: () -> Unit) {
            main.post {
                if (session !== this) return@post
                action()
                onChange?.invoke()
            }
        }
    }
}

/** Keeps the phone sending while its screen is off. */
private class StayAwake(context: Context) {
    @Suppress("DEPRECATION") // Its replacement only works while the app is on screen.
    private val wifi = context.getSystemService(WifiManager::class.java).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, LOCK_TAG)
    private val cpu = context.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, LOCK_TAG)

    init {
        wifi.acquire()
        cpu.acquire()
    }

    fun close() {
        wifi.release()
        cpu.release()
    }
}
