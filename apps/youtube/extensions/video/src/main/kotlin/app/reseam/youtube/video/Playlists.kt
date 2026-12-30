// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.video

import app.reseam.runtime.Export
import app.reseam.youtube.player.PlayerType
import java.util.concurrent.ConcurrentHashMap

object Playlists {
    // A list's next video is requested early, so the last request need not be for the playing video.
    private val playlistIds = ConcurrentHashMap<String, String>()

    /** Whether the playing video was opened from a playlist, a mix or the queue. */
    val isPlaying: Boolean
        get() = isFromList(VideoInformation.videoId)

    @Export @JvmStatic fun isFromList(videoId: String?): Boolean = videoId != null && !playlistIds[videoId].isNullOrEmpty()

    @Export
    @JvmStatic
    fun videoRequested(videoId: String?, playlistId: String?) {
        if (videoId.isNullOrEmpty()) return
        // A feed can ask for the video in the miniplayer again, without its list.
        val replays = videoId == VideoInformation.videoId && PlayerType.current == PlayerType.WATCH_WHILE_MINIMIZED
        if (replays && playlistId.isNullOrEmpty()) return
        playlistIds[videoId] = playlistId.orEmpty()
    }
}
