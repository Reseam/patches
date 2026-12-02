// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Sounds")

package app.reseam.messenger.notifications

import android.content.res.AssetFileDescriptor
import android.content.res.Resources
import app.reseam.bundle.pickedFolderFiles
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

// Messenger's sound names, and the file name (without extension) that replaces each in the sounds folder.
private val replaceable = mapOf("send" to "send", "sent" to "sent", "in_app_notification" to "message")

private val roles = ConcurrentHashMap<Int, String>()

@Export
fun registered(name: String?, resource: Int) {
    replaceable[name]?.let { roles[resource] = it }
}

/** The user's file for this sound's role, or Messenger's own sound. */
@Export
fun open(resources: Resources, resource: Int): AssetFileDescriptor =
    roles[resource]?.let(::userSound) ?: resources.openRawResourceFd(resource)

private fun userSound(role: String): AssetFileDescriptor? {
    if (!attached) return null
    val sound = app.pickedFolderFiles(NotificationSettings.soundsFolder.value).entries
        .firstOrNull { (name) -> name.substringBeforeLast('.').equals(role, ignoreCase = true) }?.value ?: return null
    return runCatching { app.contentResolver.openFileDescriptor(sound, "r")?.let { AssetFileDescriptor(it, 0, it.statSize) } }.getOrNull()
}
