// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Shortcuts")

package app.reseam.tiktok.interaction

import android.app.Application
import android.content.pm.ShortcutManager
import android.os.Build
import app.reseam.runtime.Export

@Export
fun removeAll(application: Application) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
    application.getSystemService(ShortcutManager::class.java)?.removeAllDynamicShortcuts()
}
