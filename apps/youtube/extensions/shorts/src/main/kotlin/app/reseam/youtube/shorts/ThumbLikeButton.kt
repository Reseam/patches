// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.shorts

import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.settings.ShortsSettings

private const val LIKE_STATES = 1
private const val NOT_LIKED = 1
private const val LIKED = 2
private const val ANIMATED_ICON = 44

@Export
class ThumbLikeButtonFilter : Filter() {
    init {
        addTreeRewrite(OVERLAY_TREE) { tree -> if (ShortsSettings.thumbLikeButton.value) withThumb(tree) else tree }
    }
}

private fun withThumb(tree: ByteArray): ByteArray =
    ProtoTree.rewriteAt(tree, OVERLAY + ACTION_BAR + listOf(ENTRIES, LIKE_BUTTON, LIKE_STATES, TOGGLE_BUTTON)) { states ->
        Proto.rewriteLength(states) { state, button ->
            when (state) {
                NOT_LIKED -> button.withIcon("yt_delhi_thumbs_up_not_filled_24dp")
                LIKED -> button.withIcon("yt_delhi_thumbs_up_filled_24dp")
                else -> button
            }
        }
    }

private fun ByteArray.withIcon(name: String): ByteArray =
    ProtoTree.rewriteAt(this, listOf(BUTTON)) { Proto.replace(it, mapOf(ANIMATED_ICON to null, BUTTON_ICON to name.encodeToByteArray())) }
