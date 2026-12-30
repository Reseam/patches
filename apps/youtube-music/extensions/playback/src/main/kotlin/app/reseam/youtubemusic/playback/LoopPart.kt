// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LoopPart")

package app.reseam.youtubemusic.playback

import android.app.Activity
import android.app.AlertDialog
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtubemusic.player.addSongMenuRow
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val ICON_TRANSFER_SYNC = 391L
private const val SHORTEST_LOOP = 1000L
// The app moves on to the next song at the very end.
private const val END_MARGIN = 500L

private class Loop(val videoId: String, val from: Long, val to: Long)

private val main = mainThreadHandler()
private val checkTask = Runnable(::check)
private var loop: Loop? = null

@Export fun initialize() = PlayingVideo.observe(::check)

@Export
fun addLoopRow(menu: ByteArray, items: MutableList<Any?>?) =
    addSongMenuRow(menu, items, YouTubeMusicStrings.loopPart, ICON_TRANSFER_SYNC, ::chooseLoop)

private fun check() {
    main.removeCallbacks(checkTask)
    val part = loop ?: return
    if (part.videoId != PlayingVideo.videoId) {
        loop = null
        return
    }
    val now = PlayingVideo.time ?: return
    val end = minOf(part.to, PlayingVideo.length - END_MARGIN)
    if (now >= end) PlayingVideo.seek(part.from)
    else PlayingVideo.delayUntil(end)?.let { main.postDelayed(checkTask, it) }
}

private fun chooseLoop(activity: Activity) {
    val videoId = PlayingVideo.videoId
    val current = loop
    val fields = TimeFields(activity)
    val from = fields.add(YouTubeMusicStrings.loopPartFrom, current?.from ?: 0)
    val to = fields.add(YouTubeMusicStrings.loopPartTo, current?.to ?: PlayingVideo.length)
    val dialog =
        AlertDialog.Builder(activity)
            .setTitle(YouTubeMusicStrings.loopPart)
            .setView(fields)
            .setPositiveButton(YouTubeMusicStrings.loopPartStart, null)
            .setNegativeButton(android.R.string.cancel, null)
            .apply { if (current != null) setNeutralButton(YouTubeMusicStrings.loopPartStop) { _, _ -> loop = null } }
            .show()
    // Replaces the button's own listener, which closes the dialog whatever the times are.
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
        val start = parseTime(from.text)
        val end = parseTime(to.text)?.coerceAtMost(PlayingVideo.length)
        if (start == null || end == null || end - start < SHORTEST_LOOP) {
            to.error = YouTubeMusicStrings.loopPartInvalid
        } else {
            loop = Loop(videoId, start, end)
            check()
            dialog.dismiss()
        }
    }
}
