// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.Context
import android.widget.Toast
import app.reseam.bundle.settings.BundleStrings
import kotlin.concurrent.thread

/** A file to save for the user, on the calling thread. */
fun interface MediaDownload {
    fun save(context: Context): SaveResult
}

/**
 * Collects and saves [files] in the background and says once how it went. [count] is how many files there should be,
 * for a caller that can't get them all.
 */
fun Context.saveInBackground(started: String = BundleStrings.downloadStarted, count: Int = 0, files: () -> List<MediaDownload>) {
    val app = applicationContext
    thread(name = "reseam-media-download") {
        val found = files()
        if (found.isNotEmpty()) app.showToast(started, Toast.LENGTH_SHORT)
        app.showToast(if (found.isEmpty()) BundleStrings.downloadUnavailable else saveAll(app, found, maxOf(count, found.size)))
    }
}

private fun saveAll(app: Context, files: List<MediaDownload>, count: Int): String {
    var saved = 0
    for (file in files) {
        when (file.save(app)) {
            SaveResult.SAVED -> saved++
            // Every other file would fail the same way.
            SaveResult.FOLDER_UNAVAILABLE -> return BundleStrings.downloadFolderUnavailable
            SaveResult.FAILED -> continue
        }
    }
    return when (saved) {
        0 -> BundleStrings.downloadFailed
        count -> BundleStrings.downloadFinished(saved)
        else -> BundleStrings.downloadIncomplete(count, saved)
    }
}
