// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RememberShuffle")

package app.reseam.youtubemusic.playback

import android.content.Context
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext

private const val SHUFFLED = "shuffled"

private val preferences
    get() = YouTubeContext.applicationContext.getSharedPreferences("reseam_shuffle", Context.MODE_PRIVATE)

@Volatile private var controller: Any? = null
@Volatile private var queueStarting = false

@Export
fun controller(instance: Any) {
    controller = instance
}

@Export
fun chosen(state: Enum<*>) {
    preferences.edit().putBoolean(SHUFFLED, state.name == "SHUFFLE_ALL").apply()
}

@Export
fun queueStarted() {
    queueStarting = true
}

// A new queue starts unshuffled; shuffling only takes once its songs have arrived.
@Export
fun queueChanged() {
    if (!queueStarting) return
    queueStarting = false
    val shuffle = controller ?: return
    if (preferences.getBoolean(SHUFFLED, false)) shuffleAll(shuffle)
}

@Export external fun shuffleAll(controller: Any)
