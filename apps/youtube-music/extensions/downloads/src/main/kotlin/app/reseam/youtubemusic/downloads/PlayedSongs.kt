// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlayedSongs")

package app.reseam.youtubemusic.downloads

import android.content.Context
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.savetodevice.isDownloadOver
import app.reseam.youtube.savetodevice.savedVideoIds
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val PLAYING = "VIDEO_PLAYING"
private const val DOWNLOADED = "downloaded"
// An album track can start as its music video for a moment, and skipped songs are not worth keeping.
private const val SKIP_SECONDS = 10L

private val executor = Executors.newSingleThreadScheduledExecutor { Thread(it, "reseam-played-songs") }

private val preferences
    get() = YouTubeContext.applicationContext.getSharedPreferences("reseam_played_songs", Context.MODE_PRIVATE)

@Volatile private var downloadQueue: Any? = null
@Volatile private var playingVideoId: String? = null

@Export external fun enqueue(downloadQueue: Any, action: ByteArray)

@Export
fun setDownloadQueue(instance: Any) {
    downloadQueue = instance
}

@Export
fun onStage(stage: Enum<*>, videoId: String?) {
    if (stage.name != PLAYING || videoId == null || videoId == playingVideoId) return
    playingVideoId = videoId
    executor.schedule({ if (videoId == playingVideoId) updateDownloads { download(it, videoId) } }, SKIP_SECONDS, TimeUnit.SECONDS)
}

@Export
fun onDownloadStatus(videoId: String?, status: String) {
    if (videoId != null && isDownloadOver(status)) updateDownloads { removeIfIncomplete(it, videoId) }
}

private fun updateDownloads(update: (queue: Any) -> Unit) {
    val queue = downloadQueue ?: return
    executor.execute {
        // The queue throws while signed out.
        try {
            update(queue)
        } catch (exception: Exception) {
            Logger.error(exception) { "Could not update the played songs' downloads" }
        }
    }
}

private var downloaded: Set<String>
    get() = preferences.getStringSet(DOWNLOADED, emptySet()).orEmpty()
    set(videoIds) = preferences.edit().putStringSet(DOWNLOADED, videoIds).apply()

private fun download(queue: Any, videoId: String) {
    val saved = savedVideoIds(YouTubeContext.applicationContext)
    if (videoId in saved) return
    if (downloaded.count(saved::contains) >= YouTubeMusicSettings.playedSongsLimit.value.toInt()) return
    enqueue(queue, trackDownload(videoId))
    downloaded += videoId
}

// The app plays an incomplete download instead of streaming the song, and fails.
private fun removeIfIncomplete(queue: Any, videoId: String) {
    if (videoId !in downloaded || videoId in savedVideoIds(YouTubeContext.applicationContext)) return
    downloaded -= videoId
    enqueue(queue, trackRemoval(videoId))
}
