// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("InlinePlayback")

package app.reseam.youtube.player

import app.reseam.runtime.Export

// Positioning a preview already loads its video into the player; playing follows.
private const val POSITIONED = 2

/** A feed preview positioned while an opened video holds the player takes the player over. */
@Export
fun mayStart(state: Int): Boolean = state < POSITIONED || !PlayerType.current.isMaximizedOrFullscreen
