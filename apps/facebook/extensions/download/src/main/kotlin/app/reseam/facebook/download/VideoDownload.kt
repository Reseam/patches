// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.download

import android.content.Context
import app.reseam.bundle.Logger
import app.reseam.bundle.MediaCopy
import app.reseam.bundle.MediaDownload
import app.reseam.bundle.MediaKind
import app.reseam.bundle.SaveResult
import app.reseam.bundle.saveMediaNow
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.savetodevice.mp4Tracks
import java.io.File
import java.nio.ByteBuffer

// The streams are often AV1, which many galleries can't play, so the complete file wins unless they are clearly larger.
private const val STREAMS_WORTH_JOINING = 1.2

/** The video with [id], from its complete [files], best first, or the streams its DASH [manifest] lists. */
internal fun videoDownload(id: String?, files: List<String?>, manifest: String?): MediaDownload? {
    val urls = files.filterNot { it.isNullOrEmpty() }.filterNotNull()
    return if (urls.isEmpty() && manifest.isNullOrEmpty()) null else VideoDownload("facebook_$id.mp4", urls, manifest)
}

private class Source(val url: String, val copy: MediaCopy? = null)

private class VideoDownload(private val name: String, private val files: List<String>, private val manifest: String?) : MediaDownload {
    override fun save(context: Context): SaveResult =
        sources(context.cacheDir).asSequence()
            .map { context.saveMediaNow(DownloadSettings.downloadFolder.value, it.url, name, "video/mp4", MediaKind.VIDEO, copy = it.copy) }
            .firstOrNull { it != SaveResult.FAILED } ?: SaveResult.FAILED

    /** Where to get the video, best first. A file whose size can't be read still gets its turn. */
    private fun sources(cache: File): List<Source> {
        val streams = manifest?.let(::dashStreams) ?: return files.map(::Source)
        val sizes = files.associateWith(::pixels)
        val complete = files.sortedBy { sizes[it] == null }.map(::Source)
        val joined = Source(streams.video.url, joinedWith(streams.audio, cache))
        val size = sizes.values.firstNotNullOfOrNull { it } ?: 0
        return if (streams.video.pixels > size * STREAMS_WORTH_JOINING) listOf(joined) + complete else complete + joined
    }
}

private fun pixels(url: String): Int? =
    runCatching { mp4Tracks(RemoteFile(url)).maxOf { pixels(ByteBuffer.wrap(it.trak.require("tkhd").payload)) } }
        .onFailure { Logger.warn(it) { "Reading the size of a video failed" } }
        .getOrNull()

// A track header ends with the width and height as 16.16 fixed point.
private fun pixels(trackHeader: ByteBuffer): Int =
    (trackHeader.getInt(trackHeader.limit() - 8) ushr 16) * (trackHeader.getInt(trackHeader.limit() - 4) ushr 16)
