// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DownloadedSegments")

package app.reseam.youtubemusic.sponsorblock

import android.content.Context
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.savetodevice.isDownloadOver
import app.reseam.youtube.savetodevice.savedVideoIds
import app.reseam.youtube.sponsorblock.common.Segment
import app.reseam.youtube.sponsorblock.common.executeSponsorBlockRequest
import app.reseam.youtube.sponsorblock.common.parseSponsorBlockSegments
import app.reseam.youtube.sponsorblock.common.requestSponsorBlockSegments
import java.io.IOException

private val answers
    get() = YouTubeContext.applicationContext.getSharedPreferences("reseam_downloaded_segments", Context.MODE_PRIVATE)

@Export
fun onDownloadStatus(videoId: String?, status: String) {
    if (videoId == null || !isDownloadOver(status)) return
    executeSponsorBlockRequest {
        try {
            fetch(videoId)
        } catch (error: IOException) {
            Logger.warn(error) { "Could not keep the segments of a download" }
        }
    }
}

/** A song's segments, the ones kept with its download when SponsorBlock does not answer. */
internal fun songSegments(videoId: String): List<Segment> {
    val answer =
        try {
            fetch(videoId)
        } catch (error: IOException) {
            answers.getString(videoId, null) ?: throw error
        }
    return parseSponsorBlockSegments(answer, categories)
}

private fun fetch(videoId: String): String {
    val answer = requestSponsorBlockSegments(videoId, categories)
    val downloaded = savedVideoIds(YouTubeContext.applicationContext)
    if (videoId in downloaded) keep(videoId, answer, downloaded)
    return answer
}

private fun keep(videoId: String, answer: String, downloaded: Set<String>) {
    val removed = answers.all.keys - downloaded
    answers.edit().apply { removed.forEach(::remove) }.putString(videoId, answer).apply()
}
