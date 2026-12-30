// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Hdr")

package app.reseam.tiktok.playback

import android.media.MediaFormat
import android.os.Build
import app.reseam.runtime.Export

/** Asks a video decoder to tone-map to SDR, which Android 13 and later honor. */
@Export
fun requestSdr(format: MediaFormat) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    if (format.getString(MediaFormat.KEY_MIME)?.startsWith("video/") != true) return
    format.setInteger(MediaFormat.KEY_COLOR_TRANSFER_REQUEST, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
}
