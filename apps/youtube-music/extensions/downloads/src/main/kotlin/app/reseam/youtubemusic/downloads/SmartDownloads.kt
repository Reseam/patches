// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SmartDownloads")

package app.reseam.youtubemusic.downloads

import android.content.Context
import android.os.Handler
import android.os.Looper
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtubemusic.settings.YouTubeMusicSettings

private const val PREFERENCES = "reseam_smart_downloads"
private const val REQUESTED = "requested"
private const val RUN_COMMAND = "reseam_run_command"

private val main = Handler(Looper.getMainLooper())

// The app's command runner, which every command the app runs passes through.
@Volatile private var runner: Any? = null

// Songs already sent to the downloader, oldest first. Their IDs hold no comma.
private val requested: LinkedHashSet<String> by lazy {
    preferences().getString(REQUESTED, "")!!.split(',').filterTo(LinkedHashSet()) { it.isNotEmpty() }
}

@Export
fun onRunner(instance: Any) {
    runner = instance
}

/** A command's context: it is a map the runner reads, and a download names none of its entries. */
@Export
fun emptyContext(): Map<Any, Any> = emptyMap()

@Export
fun onSongPlayed(videoId: String?) {
    if (videoId == null || runner == null) return
    if (!YouTubeMusicSettings.unlockDownloads.value || !YouTubeMusicSettings.smartDownloadsListened.value) return
    val limit = YouTubeMusicSettings.smartDownloadsLimit.value.toInt()
    synchronized(requested) {
        if (videoId in requested || requested.size >= limit) return
        requested += videoId
        preferences().edit().putString(REQUESTED, requested.joinToString(",")).apply()
    }
    main.post { run(offlineUpsell(videoId)) }
}

// The patch adds this method to the runner's class, so R8 has not renamed it.
private fun run(command: ByteArray) {
    val target = runner ?: return
    val method = target.javaClass.getDeclaredMethod(RUN_COMMAND, ByteArray::class.java)
    method.isAccessible = true
    method.invoke(target, command)
}

private fun preferences() = YouTubeContext.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
