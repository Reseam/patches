// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.download

import android.content.Context
import app.reseam.bundle.Logger
import app.reseam.bundle.MediaKind
import app.reseam.bundle.saveMediaContent
import app.reseam.x.settings.MediaSettings
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

private fun boxType(name: String) = name.fold(0) { type, char -> type shl 8 or char.code }

private val CONTAINERS = setOf("moov", "trak", "mdia", "minf", "stbl").map(::boxType).toSet()
private val COMPOSITION_OFFSETS = boxType("ctts")

/** Saves [url], one of X's GIFs, as [filename], a real GIF. When this phone can't convert it, the MP4 is saved as [mp4Name] instead. */
internal fun Context.saveAsGif(url: String, headers: Map<String, String>, filename: String, mp4Name: String): Boolean {
    val folder = MediaSettings.downloadFolder.value
    return saveMediaContent(folder, filename, "image/gif", MediaKind.IMAGE) { output ->
        val mp4 = fetchMedia(url, headers).also(::repairGif)
        runCatching { writeGif(mp4, output) }
            .onFailure {
                Logger.error(it) { "Saving $filename as an MP4, since it could not be converted" }
                saveMediaContent(folder, mp4Name, "video/mp4", MediaKind.VIDEO) { video -> video.write(mp4); true }
            }
            .isSuccess
    }
}

/** Saves one of X's GIFs as the MP4 it is. */
internal fun copyGif(input: InputStream, output: OutputStream) = output.write(input.readBytes().also(::repairGif))

/**
 * X serves GIFs as small MP4s. Its GIF muxer sets flags in each `ctts` box, where ISO/IEC
 * 14496-12 allows none, and Android's MP4 extractor rejects the whole file over them: galleries
 * that rely on it show no preview and can't play it.
 */
private fun repairGif(mp4: ByteArray) = clearCompositionFlags(ByteBuffer.wrap(mp4), 0, mp4.size)

private fun clearCompositionFlags(mp4: ByteBuffer, start: Int, end: Int) {
    var at = start
    while (at + 8 <= end) {
        val size = mp4.getInt(at).toUInt().toLong()
        val header = if (size == 1L) 16 else 8
        val boxEnd = when (size) {
            0L -> end
            1L -> at + mp4.getLong(at + 8).toInt()
            else -> at + size.toInt()
        }
        if (boxEnd <= at) return
        when (mp4.getInt(at + 4)) {
            in CONTAINERS -> clearCompositionFlags(mp4, at + header, boxEnd)
            COMPOSITION_OFFSETS -> repeat(3) { mp4.put(at + header + 1 + it, 0) }
        }
        at = boxEnd
    }
}
