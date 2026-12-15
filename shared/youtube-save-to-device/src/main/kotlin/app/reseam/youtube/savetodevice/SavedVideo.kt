// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string
import java.io.File

// PlayerResponse.videoDetails and its fields.
private const val VIDEO_DETAILS = 11
private const val DETAILS_TITLE = 15
private const val DETAILS_AUTHOR = 33
private const val DETAILS_THUMBNAIL = 25
private const val THUMBNAIL_IMAGES = 1
private const val IMAGE_URL = 1
private const val IMAGE_WIDTH = 2

// The offline video record's music metadata extension, which YouTube Music fills for songs.
private const val OFFLINE_MUSIC_METADATA = 14
private const val MUSIC_METADATA_EXTENSION = 112520939
private const val MUSIC_TITLE = 1
private const val MUSIC_ARTIST = 3
private const val MUSIC_ALBUM = 9

// FormatStream fields.
private const val FORMAT_ITAG = 1
private const val FORMAT_MIME_TYPE = 5
private const val FORMAT_LAST_MODIFIED = 11
private const val FORMAT_XTAGS = 23

internal class SavedStream(
    val cacheKey: String,
    val mimeType: String,
    val length: Long,
    val folders: List<File>,
)

internal class SavedVideo(
    val videoId: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val cover: File?,
    val streams: List<SavedStream>,
)

/** A playlist's downloaded [videos], of the [size] it has. */
internal class SavedPlaylist(val title: String, val videos: List<SavedVideo>, val size: Int)

/** Reads a video from its stored player [response] and offline [record]. */
internal fun savedVideo(videoId: String, response: ByteArray, record: ByteArray?, streams: List<SavedStream>, images: File): SavedVideo {
    val fields = Proto.fields(checkNotNull(Proto.bytes(response, VIDEO_DETAILS)))
    val music =
        record
            ?.let { Proto.bytes(it, OFFLINE_MUSIC_METADATA) }
            ?.let { Proto.bytes(it, MUSIC_METADATA_EXTENSION) }
            ?.let(Proto::fields)
    return SavedVideo(
        videoId = videoId,
        title = music?.text(MUSIC_TITLE) ?: fields.text(DETAILS_TITLE) ?: videoId,
        artist = music?.text(MUSIC_ARTIST) ?: fields.text(DETAILS_AUTHOR),
        album = music?.text(MUSIC_ALBUM),
        cover = fields.bytes(DETAILS_THUMBNAIL)?.let { thumbnail(it, images) },
        streams = streams,
    )
}

internal fun savedStream(videoId: String, format: ByteArray, length: Long, folders: List<File>): SavedStream {
    val fields = Proto.fields(format)
    val itag = checkNotNull(fields.number(FORMAT_ITAG))
    val lastModified = checkNotNull(fields.number(FORMAT_LAST_MODIFIED))
    // A format with extra tags, such as one audio track of several, is keyed by both.
    val format = fields.string(FORMAT_XTAGS)?.let { "$itag:$it" } ?: "$itag"
    return SavedStream(
        cacheKey = "$videoId.$format.$lastModified",
        mimeType = checkNotNull(fields.string(FORMAT_MIME_TYPE)).substringBefore(';').trim(),
        length = length,
        folders = folders,
    )
}

// The largest of a video's images that the downloader keeps. Each is a file named after the hash of its URL and the
// URL's extension, which can carry the query.
private fun thumbnail(thumbnail: ByteArray, images: File): File? {
    val files = images.listFiles().orEmpty().associateBy { it.name.substringBefore('.') }
    return Proto.fields(thumbnail)
        .filter { it.number == THUMBNAIL_IMAGES && it.bytes != null }
        .map { Proto.fields(checkNotNull(it.bytes)) }
        .sortedByDescending { it.number(IMAGE_WIDTH) ?: 0 }
        .firstNotNullOfOrNull { image -> image.string(IMAGE_URL)?.let { files[it.hashCode().toString()] } }
}

// Records leave unknown metadata as empty strings.
private fun List<Proto.Field>.text(number: Int): String? = string(number)?.takeIf(String::isNotBlank)
