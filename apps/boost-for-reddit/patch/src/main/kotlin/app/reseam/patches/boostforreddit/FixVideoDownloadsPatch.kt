// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.boostforreddit

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.redditclient.fixVideoDownloadsFor
import app.reseam.redditclient.bindings.RedditVideos

private const val OLD_AUDIO_TRACK = "/DASH_audio.mp4"

val fixVideoDownloads = fixVideoDownloadsFor(BOOST_FOR_REDDIT) {
    audioTrackUrl.captureAs("audio").after {
        val audio = RedditVideos.audioTrackFor(param(1))
        whenNotNull(audio) { capture("audio").assign(audio) }
    }
}

private val audioTrackUrl = method("downloadVideo") { strings(OLD_AUDIO_TRACK, "v.redd.it") }
    .point { string(OLD_AUDIO_TRACK) }
    .next { resultOf(Type.String) }
