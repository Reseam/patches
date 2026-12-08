// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DeezerSaveToDevice")

package app.reseam.deezer.savetodevice

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.savetodevice.failureReason
import app.reseam.savetodevice.id3Tag
import app.reseam.savetodevice.safeFileName
import app.reseam.savetodevice.saveFailed
import app.reseam.savetodevice.saveFolder
import app.reseam.savetodevice.saveNotifications
import app.reseam.savetodevice.saved
import app.reseam.savetodevice.settings.SaveToDeviceSettings
import app.reseam.savetodevice.settings.SaveToDeviceStrings
import app.reseam.savetodevice.treeRoot
import java.io.FileNotFoundException
import java.util.concurrent.Executors

private val executor = Executors.newSingleThreadExecutor { Thread(it, "reseam-deezer-save") }

/** Saves each finished download to the save folder once. */
@Export
fun saveNewDownloads(context: Context) {
    if (!SaveToDeviceSettings.saveNewDownloads.value) return
    val app = context.applicationContext
    executor.execute {
        // An exception leaving an executor thread would end the app's process.
        runCatching {
            val folder = saveFolder(app) ?: return@runCatching
            val handled = app.getSharedPreferences("reseam_deezer_saved_downloads", Context.MODE_PRIVATE)
            downloadedTracks(app).filterNot { handled.contains(it.id) }.forEach { track ->
                save(app, folder, track)
                handled.edit().putBoolean(track.id, true).apply()
            }
        }.onFailure { Logger.error(it) { "Could not save Deezer downloads" } }
    }
}

private fun save(context: Context, folder: Uri, track: DownloadedTrack) {
    val notifications = saveNotifications(context)
    val id = notifications.newId()
    val tags = trackTags(track.id)
    val title = tags?.title ?: track.id
    notifications.progress(id, title, SaveToDeviceStrings.saving(title), 0f)
    val resolver = context.contentResolver
    var document: Uri? = null
    try {
        val name = safeFileName(listOfNotNull(tags?.artist, title).joinToString(" - "))
        val created = DocumentsContract.createDocument(resolver, folder.treeRoot(), track.mimeType, "$name.${track.extension}")
            ?: throw FileNotFoundException("The save folder refused a new file")
        document = created
        val output = resolver.openOutputStream(created, "w") ?: throw FileNotFoundException("No output stream")
        output.buffered().use {
            if (tags != null && track.isMp3) it.write(id3Tag(tags))
            decryptTrack(track.file, track.mediaId, it)
        }
        notifications.saved(id, title, created, track.mimeType)
    } catch (exception: Exception) {
        Logger.error(exception) { "Could not save track ${track.id}" }
        document?.let { runCatching { DocumentsContract.deleteDocument(resolver, it) } }
        notifications.saveFailed(id, title, failureReason(exception))
    }
}
