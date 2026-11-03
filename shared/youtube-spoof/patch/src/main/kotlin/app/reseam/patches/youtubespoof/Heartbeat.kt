// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubespoof

import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patches.youtubecommon.videoIdGetter
import app.reseam.youtube.spoof.bindings.SpoofVideoStreams

/** Answers no heartbeat params for a video a signed-in client streams, so no heartbeats are sent. */
internal fun PatchRuntime.skipSignedInHeartbeats() {
    heartbeatParamsGetter.after {
        returnValue(
            SpoofVideoStreams.heartbeatParams(thisObject.call(videoIdGetter), result).cast(heartbeatParamsType),
        )
    }
}

private val heartbeatInfo = klass("player response heartbeat info") {
    strings("PlayerResponseHeartbeatInfo{currentVideoId=")
}

private val heartbeatInfoConstructor = heartbeatInfo.methods("heartbeat info constructor") {
    flags(AccessFlags.CONSTRUCTOR)
    custom { !isStatic && parameterTypes.isNotEmpty() }
}.single()

// Its toString names the fifth constructor argument heartbeatParams.
private val heartbeatParamsType: String
    get() = heartbeatInfoConstructor.parameterTypes[4]

// Every heartbeat controller reads the params here and only sends heartbeats when there are some.
private val heartbeatParamsGetter = method("player response heartbeat params") {
    inClass(playerResponseModel)
    params()
    returns(heartbeatParamsType)
}
