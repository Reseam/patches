// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.patch
import app.reseam.youtube.audio.bindings.AudioTracks

private const val AUDIO_TRACK = "android.media.AudioTrack"

private val startHooks = RunList<ExtMethod>()

fun onAudioTrackStart(hook: ExtMethod) = startHooks.add(hook)

/** Hands the app's audio tracks and their volume to the extension, once for all patches that change them. */
val audioTracks = patch {
    execute {
        bytecode.redirectCalls(AUDIO_TRACK, "play", AudioTracks.play)
        bytecode.redirectCalls(AUDIO_TRACK, "setVolume", AudioTracks.setVolume)
    }

    afterDependents {
        AudioTracks.onStart.implement {
            startHooks.values.forEach { call(it, param(0)) }
            returnVoid()
        }
    }
}
