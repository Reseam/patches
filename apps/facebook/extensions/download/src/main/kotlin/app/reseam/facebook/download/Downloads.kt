// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Downloads")

package app.reseam.facebook.download

import android.app.DownloadManager
import android.os.Environment
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.runtime.Export

private val unsafeFileName = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

// Facebook enqueues file downloads without a destination, which leaves them in a cache no file manager shows.
@Export
fun toPublicDownloads(request: DownloadManager.Request, title: CharSequence?) {
    if (!DownloadSettings.filesToDownloads.value) return
    val name = title?.toString()?.replace(unsafeFileName, "_")?.trim().orEmpty().ifEmpty { "facebook-file" }
    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
}

@Export
fun canSaveStory(canSave: Boolean): Boolean = canSave || DownloadSettings.saveAnyStory.value
