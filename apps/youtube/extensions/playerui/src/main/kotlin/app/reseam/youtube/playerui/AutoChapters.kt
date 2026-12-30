// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AutoChapters")

package app.reseam.youtube.playerui

import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.contains

private const val MARKERS = 4
private const val OPEN_PANEL = 6
private val autoChaptersPanel = "engagement-panel-macro-markers-auto-chapters".encodeToByteArray()

/** A video's list of markers, empty when it holds chapters YouTube made; the uploader's open another panel. */
@Export
fun withoutAutoChapters(entity: ByteArray): ByteArray {
    val automatic = Proto.bytes(entity, MARKERS)?.let { Proto.bytes(it, OPEN_PANEL) }?.contains(autoChaptersPanel) == true
    return if (automatic) Proto.replace(entity, mapOf(MARKERS to null)) else entity
}
