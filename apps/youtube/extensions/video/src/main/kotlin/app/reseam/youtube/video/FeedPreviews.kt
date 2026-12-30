// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedPreviews")

package app.reseam.youtube.video

import app.reseam.runtime.Export
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtube.player.PlayerType

/** Keeps the previews in feeds, which share the player with opened videos, from counting as the video that plays. */
@Export
fun ignore() {
    PlayingVideo.follows = { PlayerType.current != PlayerType.INLINE_MINIMAL }
}
