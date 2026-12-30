// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Fullscreen")

package app.reseam.youtubemusic.layout

import android.app.Activity
import android.view.View
import app.reseam.bundle.identifier
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtubemusic.settings.YouTubeMusicSettings

private const val ENDED = "ENDED"

// The player reports its position about once a second.
private const val END_MILLISECONDS = 2_000L

private var playback = ""
private var remaining = Long.MAX_VALUE

/** The app only reports [ENDED] for the last video of a queue, so for the others the start of the next one tells. */
@Export
fun initialize() = PlayingVideo.observe {
    if (PlayingVideo.playback != playback) {
        if (YouTubeMusicSettings.exitFullscreenAtEnd.value && remaining < END_MILLISECONDS) exit()
        playback = PlayingVideo.playback
        remaining = Long.MAX_VALUE
    }
    PlayingVideo.time?.let { remaining = PlayingVideo.length - it }
}

@Export
fun onStage(stage: Enum<*>) {
    if (stage.name == ENDED) postToMainThread(::exit)
}

private fun exit() {
    YouTubeContext.mainActivity?.let(::exitFullscreenButton)?.performClick()
}

/** Null outside fullscreen. */
internal fun exitFullscreenButton(activity: Activity): View? =
    activity.findViewById<View>(activity.identifier("exit_fullscreen_button", "id"))?.takeIf { it.visibility == View.VISIBLE }
