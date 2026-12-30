// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("RememberVideoQuality")

package app.reseam.youtube.quality

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.runtime.ChoiceValue
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.debug
import app.reseam.youtube.player.ShortsPlayer
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.video.VideoInformation
import app.reseam.youtube.video.VideoQuality

private const val SAME_AS_WIFI = "wifi"

private val onMobileData: Boolean
    get() {
        val connectivity =
            YouTubeContext.applicationContext.getSystemService(ConnectivityManager::class.java)
        return connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    }

private fun wifiQualitySetting(isShort: Boolean): ChoiceValue =
    if (isShort) VideoSettings.shortsQualityDefault else VideoSettings.videoQualityDefault

private fun networkQualitySetting(isShort: Boolean): ChoiceValue =
    when {
        !onMobileData -> wifiQualitySetting(isShort)
        isShort -> VideoSettings.shortsQualityDefaultMobile
        else -> VideoSettings.videoQualityDefaultMobile
    }

private fun defaultResolution(isShort: Boolean): Int {
    val resolution =
        networkQualitySetting(isShort).value.takeUnless { it == SAME_AS_WIFI }
            ?: wifiQualitySetting(isShort).value
    return resolution.toIntOrNull() ?: VideoQuality.AUTOMATIC
}

internal val defaultQualityResolution: Int
    get() = defaultResolution(ShortsPlayer.isActive)

private const val REMEMBERED_PLAYBACKS = 32
private val started = LruCache<String, Boolean>(REMEMBERED_PLAYBACKS)

/**
 * Stores the default quality for [playback] before YouTube picks its first stream. Changed once it plays,
 * YouTube drops what it loaded and a Short starts over.
 */
@Export
fun choosingStream(store: Any, playback: String?) {
    if (playback.isNullOrEmpty() || started.put(playback, true) != null) return
    val resolution = defaultResolution(VideoInformation.lastVideoIdIsShort)
    if (resolution == VideoQuality.AUTOMATIC) return
    Logger.debug { "Starting $playback at $resolution" }
    storeQuality(store, resolution, playback)
}

@Export external fun storeQuality(store: Any, resolution: Int, playback: String)

/** Implemented on the app's streams by the patch. */
@Export
interface Stream {
    @Export fun patch_getResolution(): Int
}

/** The best of [streams] when a video has none as high as the picked quality, for which both limits are the same. */
@Export
fun closestToPicked(streams: List<*>, lowest: Int, highest: Int): List<*> {
    if (lowest != highest) return streams
    val best = streams.maxOfOrNull { (it as Stream).patch_getResolution() } ?: return streams
    if (best >= lowest) return streams
    Logger.debug { "No stream at $lowest, playing $best" }
    return streams.filter { (it as Stream).patch_getResolution() == best }
}

@Export
fun newVideoStarted(controller: VideoInformation.PlaybackController) {
    VideoQuality.setDesiredResolution { defaultQualityResolution }
}

@Export
fun userChangedQuality(resolution: Int) {
    if (!VideoSettings.rememberVideoQuality.value) return
    networkQualitySetting(ShortsPlayer.isActive).value = resolution.toString()
    Logger.debug { "Remembered video quality: $resolution" }
}

@Export
fun userChangedShortsQuality(index: Int) {
    VideoQuality.available?.getOrNull(index)?.let {
        userChangedQuality(it.patch_getResolution())
    }
}
