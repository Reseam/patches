// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.download

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import app.reseam.bundle.MediaDownload
import app.reseam.bundle.MediaKind
import app.reseam.bundle.SaveResult
import app.reseam.bundle.saveMediaNow
import app.reseam.facebook.settings.DownloadSettings

internal class PhotoDownload(private val id: String?, private val url: String) : MediaDownload {
    override fun save(context: Context): SaveResult {
        val extension = MimeTypeMap.getFileExtensionFromUrl(Uri.parse(url).path.orEmpty()).ifEmpty { "jpg" }
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "image/jpeg"
        return context.saveMediaNow(DownloadSettings.downloadFolder.value, url, "facebook_$id.$extension", mimeType, MediaKind.IMAGE)
    }
}
