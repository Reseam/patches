// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Messenger")

package app.reseam.facebook.chat

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import app.reseam.facebook.settings.ChatSettings
import app.reseam.runtime.Export

private const val MESSENGER = "com.facebook.orca"

// Falls back to Facebook's own Chats when Messenger isn't installed.
@Export
fun open(context: Context?): Boolean {
    if (context == null || !ChatSettings.openInMessenger.value) return false
    val launch = context.packageManager.getLaunchIntentForPackage(MESSENGER) ?: return false
    return try {
        context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
