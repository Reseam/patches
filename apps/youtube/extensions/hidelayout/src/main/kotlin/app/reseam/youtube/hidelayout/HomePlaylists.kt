// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HomePlaylists")

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.litho.Card

private const val HOME = "FEwhat_to_watch"
internal const val MIX = "RD"

/** Whether [tree] is a card YouTube sent for Home that plays a playlist, which courses and podcasts are too. */
@Export
fun isHomePlaylist(tree: ByteArray?): Boolean {
    val tap = tree?.let { Card.of(it)?.tap(it) } ?: return false
    return tap.page == HOME && tap.playlistId?.startsWith(MIX) == false
}
