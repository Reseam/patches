// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ChatPopups")

package app.reseam.messenger.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import app.reseam.runtime.Export

private const val CHATS_CHANNEL = "messenger_orca_050_messaging"

/** Keeps the Chats channel able to pop up when Messenger lowers it, unless the user lowered it. */
@Export
fun importance(channel: NotificationChannel?, importance: Int): Int {
    if (channel?.id != CHATS_CHANNEL || importance >= NotificationManager.IMPORTANCE_HIGH) return importance
    val userLowered = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && channel.hasUserSetImportance()
    return if (userLowered) importance else NotificationManager.IMPORTANCE_HIGH
}
