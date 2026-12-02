// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("OriginalPhotos")

package app.reseam.messenger.media

import android.graphics.BitmapFactory
import android.net.Uri
import app.reseam.messenger.settings.MediaSettings
import app.reseam.runtime.Export
import java.io.File

// Larger photos still go through Messenger's resize, as the server rejects them.
private const val MAX_ORIGINAL_BYTES = 20L * 1024 * 1024

/** The photo's own size for a JPEG small enough to send as it is, so Messenger's resize keeps every pixel. */
@Export
fun maxSide(path: String?, requested: Double): Double {
    if (!MediaSettings.originalPhotos.value || path == null) return requested
    val file = File(Uri.parse(path).path ?: path)
    if (!file.isFile || file.length() > MAX_ORIGINAL_BYTES) return requested
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outMimeType != "image/jpeg") return requested
    return maxOf(bounds.outWidth, bounds.outHeight).toDouble().coerceAtLeast(requested)
}
