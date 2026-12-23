// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SongMenu")

package app.reseam.youtubemusic.player

import android.app.Activity
import android.view.View
import app.reseam.bundle.findActivity
import app.reseam.runtime.Export
import app.reseam.youtube.core.Menus
import app.reseam.youtube.core.Proto
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtubemusic.queue.MenuTarget
import java.util.WeakHashMap

private val rows = WeakHashMap<Any, (Activity) -> Unit>()

// The patch emits this body.
@Export external fun parseItem(bytes: ByteArray): Any

/** Adds a row to the [menu] of the song that plays. */
fun addSongMenuRow(menu: ByteArray, items: MutableList<Any?>?, title: String, icon: Long, onClick: (Activity) -> Unit) {
    if (items == null || PlayingVideo.videoId.isEmpty() || MenuTarget.of(menu)?.videoId != PlayingVideo.videoId) return
    val item = Proto.Writer().bytes(Menus.ITEM_TEXT, Menus.text(title)).bytes(Menus.ITEM_ICON, Menus.icon(icon))
    items += parseItem(Proto.Writer().message(Menus.SERVICE_ITEM, item).toByteArray()).also { rows[it] = onClick }
}

@Export
fun onClick(item: Any?, view: View?) {
    val open = rows[item] ?: return
    view?.context?.findActivity()?.let(open)
}
