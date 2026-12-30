// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.youtube.playback.bindings.PlayingVideo

val playingVideo = patch {
    execute {
        PlayingVideo.seekTo.implement {
            val player = param(0).cast(playerParameterBuilderVideoClass.descriptor)
            returnValue(player.call(playerSeekMethod, param(1), staticField(playerSeekSource)))
        }
        playerConstructor.after { PlayingVideo.setPlayer(thisObject) }
        // The first response and nonce are the video's, the second ones an ad's.
        videoStageEventConstructor.before {
            whenNotNull(param(1)) { PlayingVideo.setVideo(param(1).call(videoIdGetter), param(4)) }
        }
        playerTimeMethod.before { PlayingVideo.setVideoTime(param(0), param(2), param(3), param(8)) }
        mediaSessionState.before { PlayingVideo.setPlaybackState(capture("session"), capture("playbackState")) }
        mediaSessionMetadata.before { PlayingVideo.setMetadata(capture("metadata")) }
    }
}

// The media session wrapper hands every playback state on to the framework session here.
val mediaSessionState = method("mediaSessionStateSetter") {
    calls { owner("android.media.session.MediaSession"); name("setPlaybackState") }
}.point { invokeVirtual { owner("android.media.session.MediaSession"); name("setPlaybackState") } }
    .captureArgumentAs("session", 0, "android.media.session.MediaSession")
    .captureArgumentAs("playbackState", 1, "android.media.session.PlaybackState")

private val mediaSessionMetadata = method("mediaSessionMetadataSetter") {
    calls { owner("android.media.session.MediaSession"); name("setMetadata") }
}.point { invokeVirtual { owner("android.media.session.MediaSession"); name("setMetadata") } }
    .captureArgumentAs("metadata", 1, "android.media.MediaMetadata")
