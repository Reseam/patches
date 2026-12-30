// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ClearDisplay")

package app.reseam.tiktok.playback

import app.reseam.runtime.Export
import java.util.Collections
import java.util.WeakHashMap

private val clearCells = Collections.newSetFromMap(WeakHashMap<Any, Boolean>())

@Export
fun remember(cell: Any, clear: Boolean) {
    if (clear) clearCells.add(cell) else clearCells.remove(cell)
}

/** Buttons that already show would blink if told to show. */
@Export
fun sync(cell: Any) {
    val clear = isFeedClear(cell)
    if (clear || cell in clearCells) setClear(cell, clear)
}

@Export external fun isFeedClear(cell: Any): Boolean

@Export external fun setClear(cell: Any, clear: Boolean)
