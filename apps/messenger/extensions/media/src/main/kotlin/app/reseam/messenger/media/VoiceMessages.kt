// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VoiceMessages")

package app.reseam.messenger.media

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import app.reseam.bundle.Logger
import app.reseam.messenger.settings.MediaSettings
import app.reseam.runtime.Export
import java.io.File
import java.util.concurrent.Executors

private const val FOLDER = "Messenger"

private val io = Executors.newSingleThreadExecutor()

private lateinit var app: Context

@Export
fun init(application: Application) {
    app = application
}

/** Saves a voice message once Messenger has its file, the first time it plays. */
@Export
fun played(file: Uri?) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !MediaSettings.saveVoiceMessages.value || file?.scheme != "file") return
    val source = File(file.path ?: return)
    io.execute { runCatching { save(app, source) }.onFailure { Logger.error(it) { "Saving voice message ${source.name} failed" } } }
}

private fun save(context: Context, source: File) {
    val directory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Environment.DIRECTORY_RECORDINGS else Environment.DIRECTORY_MUSIC
    val resolver = context.contentResolver
    val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val relativePath = "$directory/$FOLDER/"
    // Messenger plays from a cache that names every file .cnt, and the media store takes only audio here.
    val type = MediaMetadataRetriever().use {
        it.setDataSource(source.path)
        checkNotNull(it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)) { "The file has no media type" }
    }
    val name = "${source.nameWithoutExtension}.${MimeTypeMap.getSingleton().getExtensionFromMimeType(type)}"
    val exists = resolver.query(
        collection,
        arrayOf(MediaStore.MediaColumns._ID),
        "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
        arrayOf(name, relativePath),
        null,
    )?.use { it.count > 0 } ?: false
    if (exists) return
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, type)
        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val target = resolver.insert(collection, values) ?: return
    resolver.openOutputStream(target)?.use { output -> source.inputStream().use { it.copyTo(output) } }
    resolver.update(target, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
}
