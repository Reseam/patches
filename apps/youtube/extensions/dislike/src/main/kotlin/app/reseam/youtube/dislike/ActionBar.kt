// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.dislike

import app.reseam.youtube.core.LikeCommand
import app.reseam.youtube.settings.VideoSettings

internal const val ACTION_BAR = "compactify_video_action_bar"

// The bar can be drawn before the player reports its video, so its video comes from its own like command.
@Volatile private var actionBarVideo: ReturnYouTubeDislike? = null

internal fun isInActionBar(path: CharSequence): Boolean = path.startsWith("$ACTION_BAR.e")

/** The video whose votes the button at [path] shows. */
internal fun votedVideo(path: CharSequence): ReturnYouTubeDislike? = if (isInActionBar(path)) actionBarVideo else currentVideoData

/** A tree rewrite that leaves the bar as it is and remembers which video it is for. */
internal fun rememberActionBarVideo(bar: ByteArray): ByteArray = bar.also {
    if (!VideoSettings.rydEnabled.value) return@also
    LikeCommand.find(bar)?.let(LikeCommand::videoId)?.let { id -> actionBarVideo = getFetchForVideoId(id) }
}
