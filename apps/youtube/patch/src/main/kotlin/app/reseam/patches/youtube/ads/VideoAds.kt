// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.ads

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.isSet
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.ClientContextEndpoint
import app.reseam.patches.youtube.internal.clientContextHook
import app.reseam.patches.youtube.internal.overrideClientContextOsName
import app.reseam.youtube.ads.bindings.Ads
import app.reseam.youtube.settings.AdsSettings
import app.reseam.youtube.settings.YouTubeStrings

val videoAds = patch(YouTubePatchStrings.videoAds) {
    description(YouTubePatchStrings.videoAdsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(clientContextHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Ads, YouTubeStrings.sectionAds, AdsSettings.hideVideoAds))

    execute {
        overrideClientContextOsName(ClientContextEndpoint.REEL, AdsSettings.hideVideoAds, "Android Automotive")
        gate(AdsSettings.hideVideoAds) {
            loadVideoAds.alwaysReturn()
            adSlotSteps.all.forEach { step ->
                if (step.returnType == Type.Void) step.alwaysReturn()
                else step.before { returnValue(callStatic(step.returnType, "empty", "()${step.returnType}")) }
            }
        }
    }
}

private val loadVideoAds = method("loadVideoAds") {
    strings(
        "TriggerBundle doesn't have the required metadata specified by the trigger ",
        "Ping migration no associated ping bindings for activated trigger: ",
    )
    params(Type.List)
    returns(Type.Void)
}

// YouTube can hold a video until its preroll slot is done, which never happens when the ad does not load.
private val adSlotScheduler = klass("ad slot scheduler") {
    strings("Bootstrapped layout construction resulted in non PlayerBytesLayout.")
}

private val adSlotSteps = methods("ad slot steps") {
    inClass(adSlotScheduler)
    flags(AccessFlags.PUBLIC)
    custom { !isStatic && name != "<init>" && !AccessFlags.FINAL.isSet(info.accessFlags) }
}
