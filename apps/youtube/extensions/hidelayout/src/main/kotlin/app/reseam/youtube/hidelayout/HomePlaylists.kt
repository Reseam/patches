// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HomePlaylists")

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardFacts
import app.reseam.youtube.navigation.BrowsePage

internal const val MIX = "RD"

/** Whether [tree] is a card YouTube sent for Home that plays a playlist, which courses and podcasts are too. */
@Export
fun isHomePlaylist(tree: ByteArray?): Boolean {
    if (tree == null || CardFacts.originPage[tree] != BrowsePage.HOME) return false
    return Card.of(tree)?.tap(tree)?.playlistId?.startsWith(MIX) == false
}
