// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PhotoViewerDownloads")

package app.reseam.facebook.download

import android.content.Context
import android.view.MenuItem
import app.reseam.bundle.saveInBackground
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.runtime.Export
import com.facebook.graphservice.interfaces.Tree

// The size the viewer shows and Facebook's own save takes.
private val IMAGE = "imageHigh".hashCode()

/** What Facebook's own Save photo does while the setting is on, so every download goes to the same folder. */
@Export
fun saveAction(context: Context, photo: Any): MenuItem.OnMenuItemClickListener? {
    if (!DownloadSettings.downloadVideos.value) return null
    return MenuItem.OnMenuItemClickListener {
        photo as Tree
        val file = photo.getTree(IMAGE)?.getString(URI)?.let { PhotoDownload(photo.getString(ID), it) }
        context.saveInBackground { listOfNotNull(file) }
        true
    }
}
