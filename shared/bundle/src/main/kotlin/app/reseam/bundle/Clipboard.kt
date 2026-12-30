// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast

fun Context.copyToClipboard(text: String, confirmation: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))
    // Android 13 and later confirm clipboard writes themselves.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) showToast(confirmation, Toast.LENGTH_SHORT)
}
