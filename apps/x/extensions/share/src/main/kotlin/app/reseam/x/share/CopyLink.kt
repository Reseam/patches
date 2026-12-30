// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CopyLink")

package app.reseam.x.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import app.reseam.bundle.showToast
import app.reseam.runtime.Export

/** Copies a post's [link] as the share settings want it. Android 13 and later show what was copied themselves. */
@Export
fun copy(context: Context, link: String, copiedMessage: Int) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, rewrite(link)))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) context.showToast(context.getText(copiedMessage))
}
