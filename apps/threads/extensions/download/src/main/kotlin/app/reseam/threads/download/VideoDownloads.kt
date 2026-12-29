// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoDownloads")

package app.reseam.threads.download

import android.content.Context
import app.reseam.bundle.MediaDownload
import app.reseam.bundle.MediaKind
import app.reseam.bundle.SaveResult
import app.reseam.bundle.saveInBackground
import app.reseam.bundle.saveMediaNow
import app.reseam.runtime.Export
import app.reseam.threads.settings.DownloadSettings
import app.reseam.threads.settings.ThreadsStrings

@Export
external fun isVideo(media: Any): Boolean

@Export
external fun idOf(media: Any): String?

/** The complete video files Meta offers for [media]. */
@Export
external fun versions(media: Any): List<Any?>?

@Export
external fun urlOf(version: Any): String?

@Export
external fun widthOf(version: Any): Int?

@Export
external fun heightOf(version: Any): Int?

/** What the save action is called for [media]; [stock] names photos. */
@Export
fun saveLabel(stock: String, media: Any?): String =
    if (media != null && DownloadSettings.saveVideos.value && isVideo(media)) ThreadsStrings.saveVideo else stock

/** Saves [media] when it is a video; Threads saves photos itself. */
@Export
fun save(context: Context, media: Any?): Boolean {
    if (media == null || !DownloadSettings.saveVideos.value || !isVideo(media)) return false
    val name = "threads_${idOf(media)}.mp4"
    val url = versions(media).orEmpty().filterNotNull().maxByOrNull(::pixels)?.let(::urlOf)
    context.saveInBackground { listOfNotNull(url?.let { VideoDownload(it, name) }) }
    return true
}

private class VideoDownload(private val url: String, private val name: String) : MediaDownload {
    override fun save(context: Context): SaveResult =
        context.saveMediaNow(DownloadSettings.downloadFolder.value, url, name, "video/mp4", MediaKind.VIDEO)
}

private fun pixels(version: Any) = (widthOf(version) ?: 0) * (heightOf(version) ?: 0)
