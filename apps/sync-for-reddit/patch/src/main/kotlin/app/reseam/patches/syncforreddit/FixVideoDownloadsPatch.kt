// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.replace
import app.reseam.patches.redditclient.fixVideoDownloadsFor
import app.reseam.redditclient.bindings.RedditVideos

val fixVideoDownloads = fixVideoDownloadsFor(SYNC_FOR_REDDIT) {
    videoBase.after {
        whenNotNull(result) { returnValue(RedditVideos.videoBase(result)) }
    }
    parseManifest.point {
        invokeVirtual { name("contains") }
        argument(1) { string("audio") }
    }.redirectTo(RedditVideos.containsIgnoringCase)
    videoTrack.replace { returnValue(RedditVideos.bestVideoTrack(param(0))) }
    audioTrack.replace { returnValue(RedditVideos.bestAudioTrack(param(0))) }
}

private val videoBase = method("videoBase") {
    strings("/DASHPlaylist.mpd", "/DASH_1080")
    params(Type.String)
    returns(Type.String)
}

private val parseManifest = method("parseManifest") {
    strings("Video url: ", "Audio url: ")
    params("com.android.volley.NetworkResponse")
}

private val videoTrack = method("videoTrack") {
    strings("Representation", "bandwidth")
    params("org.w3c.dom.Element")
    returns(Type.String)
}

private val audioTrack = method("audioTrack") {
    strings("Representation", "DASH_audio")
    params("org.w3c.dom.Element")
    returns(Type.String)
}
