// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MixPlaylists")

package app.reseam.youtube.hidelayout

import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.litho.FilterGroup.ByteArrayFilterGroup

private val mixContextExceptions = listOf("V.ED", "java.lang.ref.WeakReference")
private val mixBufferExceptions = ByteArrayFilterGroup(null, "cell_description_body", "channel_profile")
private val mixPlaylists = ByteArrayFilterGroup(null, "&list=")

internal fun isMixPlaylist(tree: ByteArray): Boolean =
    mixPlaylists.check(tree).isFiltered && !mixBufferExceptions.check(tree).isFiltered

@Export
fun filterMixPlaylists(conversionContext: Any?, tree: ByteArray?): Boolean {
    if (tree == null || !isMixPlaylist(tree)) return false
    val context = conversionContext.toString()
    val hide = mixContextExceptions.none { it in context }
    if (hide) Logger.debug { "Filtered mix playlist" }
    return hide
}
