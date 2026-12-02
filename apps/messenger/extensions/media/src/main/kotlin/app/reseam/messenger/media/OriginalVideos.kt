// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("OriginalVideos")

package app.reseam.messenger.media

import android.net.Uri
import app.reseam.messenger.settings.MediaSettings
import app.reseam.runtime.Export
import java.io.File

private const val MAX_ORIGINAL_BYTES = 25L * 1024 * 1024

/** Messenger's passthrough answer, or true for a video small enough to send as it is. Edited videos are forced to re-encode later anyway. */
@Export
fun passthrough(passthrough: Boolean, source: String?): Boolean {
    if (passthrough || !MediaSettings.originalVideos.value || source == null) return passthrough
    val file = File(Uri.parse(source).path ?: source)
    return file.isFile && file.length() <= MAX_ORIGINAL_BYTES
}
