// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.ads

import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.signatureCheck

private const val BINDER = "android.os.IBinder"

// Other apps reach Audience Network only by binding these; its exported activities follow a bind.
val blockAudienceNetwork = patch(FacebookPatchStrings.blockAudienceNetwork) {
    description(FacebookPatchStrings.blockAudienceNetworkDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)

    execute {
        audienceNetworkBind.alwaysReturnNull()
        remoteAdServiceBind.alwaysReturnNull()
    }
}

private val audienceNetworkBind = method("audienceNetworkBind") {
    inClass(klass("com.facebook.audiencenetwork.AudienceNetworkService"))
    returns(BINDER)
}

private val remoteAdServiceBind = klass("com.facebook.ads.internal.ipc.AudienceNetworkRemoteService").method("onBind")
