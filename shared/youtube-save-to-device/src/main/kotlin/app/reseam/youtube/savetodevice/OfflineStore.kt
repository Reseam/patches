// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string
import java.io.File
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

private const val PREFERENCES = "youtube"
private const val ENCRYPTION_KEY = "downloads_encryption_key"
private const val ACCOUNT_FOLDER_PREFIX = "offline_identity_nonce_mapping_"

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

private const val PLAYLIST_TITLE = 5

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

// A signed-in account's library: its name, and the folder its streams are in.
private class Account(val identity: String, val streamFolder: String)

/**
 * The app's offline library as its downloader lays it out: per signed-in account, a database named after the
 * account and a stream cache in a folder the shared preferences map it to.
 */
internal class OfflineStore(private val context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    val key: SecretKey
        get() =
            SecretKeySpec(
                Base64.decode(checkNotNull(preferences.getString(ENCRYPTION_KEY, null)), Base64.DEFAULT),
                "AES",
            )

    private val accounts: List<Account>
        get() =
            preferences.all.mapNotNull { (name, folder) ->
                if (name.startsWith(ACCOUNT_FOLDER_PREFIX) && folder is String)
                    Account(name.removePrefix(ACCOUNT_FOLDER_PREFIX), folder)
                else null
            }

    /** Whether a video, or any video of a playlist, is stored. Menus ask while they open, so this reads only the stream rows. */
    fun isSaved(target: SaveTarget): Boolean =
        when (target) {
            is SaveTarget.Video -> inAnyAccount { it.exists(SAVED_VIDEO, target.id) }
            is SaveTarget.Playlist -> inAnyAccount { it.exists(SAVED_PLAYLIST_VIDEO, target.id) }
        }

    /** Whether the library has [target], stored or still downloading. */
    operator fun contains(target: SaveTarget): Boolean =
        when (target) {
            is SaveTarget.Video -> inAnyAccount { it.exists(VIDEO, target.id) }
            is SaveTarget.Playlist -> inAnyAccount { it.exists(PLAYLIST, target.id) }
        }

    /** Whether a video, or every video of a playlist that has not [failed], is stored. */
    fun isDownloaded(target: SaveTarget, failed: (String) -> Boolean): Boolean =
        when (target) {
            is SaveTarget.Video -> isSaved(target)
            is SaveTarget.Playlist ->
                inAnyAccount { database ->
                    val videos = playlistVideos(database, target.id)
                    videos.isNotEmpty() && videos.all { database.exists(SAVED_VIDEO, it) || failed(it) }
                }
        }

    /** Whether the library has [videoId] in [playlist]. */
    fun inPlaylist(playlist: SaveTarget.Playlist, videoId: String): Boolean =
        inAnyAccount { it.exists(PLAYLIST_VIDEO, playlist.id, videoId) }

    private fun inAnyAccount(query: (SQLiteDatabase) -> Boolean): Boolean =
        accounts.any { read(it, query) == true }

    private fun playlistVideos(database: SQLiteDatabase, playlistId: String): List<String> =
        database
            .rawQuery("SELECT video_id FROM playlist_video WHERE playlist_id = ? ORDER BY index_in_playlist", arrayOf(playlistId))
            .use { rows -> buildList { while (rows.moveToNext()) add(rows.getString(0)) } }

    fun video(videoId: String): SavedVideo? =
        accounts.firstNotNullOfOrNull { account -> read(account) { video(it, videoId, account) } }

    fun playlist(playlistId: String): SavedPlaylist? =
        accounts.firstNotNullOfOrNull { account ->
            read(account) { database ->
                val record =
                    database.blob("SELECT offline_playlist_data_proto FROM playlistsV13 WHERE id = ?", playlistId)
                        ?: return@read null
                val videos = playlistVideos(database, playlistId)
                val saved = videos.mapNotNull { video(database, it, account) }
                SavedPlaylist(Proto.string(record, PLAYLIST_TITLE) ?: playlistId, saved, videos.size)
            }
        }

    // Storage locations the downloader can choose: each external files directory, then internal storage.
    private fun streamFolders(account: Account): List<File> =
        (context.getExternalFilesDirs(null).filterNotNull() + context.filesDir).map {
            File(it, "offline/${account.streamFolder}/streams")
        }

    private fun <T> read(account: Account, query: (SQLiteDatabase) -> T?): T? {
        val path = context.getDatabasePath("offline.${account.identity}.db")
        if (!path.exists()) return null
        return SQLiteDatabase.openDatabase(path.path, null, SQLiteDatabase.OPEN_READONLY).use(query)
    }

    private fun video(database: SQLiteDatabase, videoId: String, account: Account): SavedVideo? {
        val folders = streamFolders(account)
        val streams =
            database
                .rawQuery(
                    "SELECT format_stream_proto, bytes_total, bytes_transferred FROM streams WHERE video_id = ?",
                    arrayOf(videoId),
                )
                .use { rows ->
                    buildList {
                        while (rows.moveToNext()) {
                            val length = rows.getLong(1)
                            if (length <= 0 || rows.getLong(2) < length) return null
                            add(stream(videoId, rows.getBlob(0), length, folders))
                        }
                    }
                }
        if (streams.isEmpty()) return null
        val (response, record) =
            database
                .rawQuery(
                    "SELECT player_response_proto, offline_video_data_proto FROM videosV2 WHERE id = ? AND deleted = 0",
                    arrayOf(videoId),
                )
                .use { if (it.moveToFirst()) it.getBlob(0) to it.getBlob(1) else return null }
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
            cover = fields.bytes(DETAILS_THUMBNAIL)?.let { thumbnail(it, account) },
            streams = streams,
        )
    }

    private fun stream(videoId: String, format: ByteArray, length: Long, folders: List<File>): SavedStream {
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
    private fun thumbnail(thumbnail: ByteArray, account: Account): File? {
        val images = File(context.filesDir, "offline/${account.identity}/data/images")
        val files = images.listFiles().orEmpty().associateBy { it.name.substringBefore('.') }
        return Proto.fields(thumbnail)
            .filter { it.number == THUMBNAIL_IMAGES && it.bytes != null }
            .map { Proto.fields(checkNotNull(it.bytes)) }
            .sortedByDescending { it.number(IMAGE_WIDTH) ?: 0 }
            .firstNotNullOfOrNull { image -> image.string(IMAGE_URL)?.let { files[it.hashCode().toString()] } }
    }
}

private const val COMPLETE_STREAMS =
    "SELECT video_id FROM streams GROUP BY video_id HAVING MIN(bytes_total > 0 AND bytes_transferred >= bytes_total) = 1"
private const val VIDEO = "SELECT 1 FROM videosV2 WHERE id = ? AND deleted = 0 LIMIT 1"
private const val PLAYLIST = "SELECT 1 FROM playlistsV13 WHERE id = ? LIMIT 1"
private const val PLAYLIST_VIDEO = "SELECT 1 FROM playlist_video WHERE playlist_id = ? AND video_id = ? LIMIT 1"
private const val SAVED_VIDEO =
    "SELECT 1 FROM videosV2 WHERE id = ? AND deleted = 0 AND id IN ($COMPLETE_STREAMS) LIMIT 1"
private const val SAVED_PLAYLIST_VIDEO =
    "SELECT 1 FROM playlist_video WHERE playlist_id = ? AND video_id IN ($COMPLETE_STREAMS) LIMIT 1"

// Records leave unknown metadata as empty strings.
private fun List<Proto.Field>.text(number: Int): String? = string(number)?.takeIf(String::isNotBlank)

private fun SQLiteDatabase.exists(sql: String, vararg arguments: String): Boolean =
    rawQuery(sql, arguments).use { it.moveToFirst() }

private fun SQLiteDatabase.blob(sql: String, argument: String): ByteArray? =
    rawQuery(sql, arrayOf(argument)).use { if (it.moveToFirst()) it.getBlob(0) else null }
