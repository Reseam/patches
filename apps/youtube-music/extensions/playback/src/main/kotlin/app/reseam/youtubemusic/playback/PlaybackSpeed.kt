// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlaybackSpeed")

package app.reseam.youtubemusic.playback

import android.app.Activity
import android.app.AlertDialog
import app.reseam.runtime.Export
import app.reseam.youtubemusic.player.addSongMenuRow
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings
import java.lang.ref.WeakReference

private const val ICON_ADJUST = 831L
private val speeds = listOf("0.5", "0.75", "1.0", "1.25", "1.5", "1.75", "2.0")

private var player = WeakReference<Any>(null)
private var changeReason: Any? = null

// The patch emits this body.
@Export external fun setRate(player: Any, rate: Float, reason: Any?)

/** The speed to play at. The app sets one for every song, so its player and [reason] are kept for later changes. */
@Export
fun rate(current: Any, original: Float, reason: Any?): Float {
    player = WeakReference(current)
    changeReason = reason
    return YouTubeMusicSettings.playbackSpeed.value.toFloatOrNull() ?: original
}

@Export
fun addRow(menu: ByteArray, items: MutableList<Any?>?) =
    addSongMenuRow(menu, items, YouTubeMusicStrings.playbackSpeed, ICON_ADJUST, ::chooseSpeed)

private fun chooseSpeed(activity: Activity) {
    val setting = YouTubeMusicSettings.playbackSpeed
    AlertDialog.Builder(activity)
        .setTitle(YouTubeMusicStrings.playbackSpeed)
        .setSingleChoiceItems(speeds.map { "$it×" }.toTypedArray(), speeds.indexOf(setting.value.ifEmpty { "1.0" })) { dialog, index ->
            setting.value = speeds[index]
            player.get()?.let { setRate(it, speeds[index].toFloat(), changeReason) }
            dialog.dismiss()
        }
        .setNegativeButton(android.R.string.cancel, null)
        .show()
}
