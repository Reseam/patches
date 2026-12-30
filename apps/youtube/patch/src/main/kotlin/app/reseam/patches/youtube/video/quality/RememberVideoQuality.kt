// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.video.quality

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.highestResolution
import app.reseam.patches.youtube.internal.implementStreamResolution
import app.reseam.patches.youtube.internal.lowestResolution
import app.reseam.patches.youtube.internal.onCreateHook
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtube.internal.qualityStore
import app.reseam.patches.youtube.internal.setPlaybackSpeedMethod
import app.reseam.patches.youtube.internal.storePickedQuality
import app.reseam.patches.youtube.internal.streamChoice
import app.reseam.patches.youtube.internal.streamsWithinLimits
import app.reseam.patches.youtube.internal.videoInformationHook
import app.reseam.patches.youtube.internal.videoQualityClass
import app.reseam.youtube.quality.bindings.RememberVideoQuality
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings

private val qualityMenuParent = method("video quality menu parent") {
    strings("VIDEO_QUALITIES_MENU_BOTTOM_SHEET_FRAGMENT")
    returns(Type.Void)
}

private val qualityMenuClass = classTarget("video quality menu class") {
    bytecode.findClass(qualityMenuParent.owner) ?: error("The video quality menu class is missing")
}

private val qualityItemClick = method("video quality item click") {
    inClass(qualityMenuClass)
    name("onItemClick")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(Type.Void)
    paramCount(4)
    param(2, Type.Int)
    param(3, Type.Long)
    custom { parameterTypes[0].startsWith("L") && parameterTypes[1].startsWith("L") }
}

private val qualitySetter = method("player quality setter") {
    inClass(klass(setPlaybackSpeedMethod.owner))
    params(videoQualityClass.descriptor)
    returns(Type.Void)
}

private val qualityChangedMethod = method("video quality command") {
    calls(qualitySetter)
    paramCount(1)
    custom { returnType.startsWith("L") }
}

private val qualityChangedValue = qualityChangedMethod.point("selected video quality") {
    invokeDirect { owner(videoQualityClass.descriptor); name("<init>") }
}.captureArgumentAs("quality", 1, Type.Int)

val rememberVideoQuality = patch(YouTubePatchStrings.rememberVideoQuality) {
    description(YouTubePatchStrings.rememberVideoQualityDescription)
    compatibleWith(YOUTUBE)
    dependsOn(videoInformationHook, playerTypeHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Video, YouTubeStrings.sectionVideoQuality, VideoSettings.videoQualityDefault, VideoSettings.videoQualityDefaultMobile, VideoSettings.shortsQualityDefault, VideoSettings.shortsQualityDefaultMobile, VideoSettings.rememberVideoQuality))

    execute {
        onCreateHook(RememberVideoQuality.newVideoStarted)
        streamChoice.before {
            RememberVideoQuality.choosingStream(thisObject.fieldOfType(qualityStore.descriptor), param(2))
        }
        implementStreamResolution()
        streamsWithinLimits.after {
            result.assign(RememberVideoQuality.closestToPicked(result, thisObject.field(lowestResolution), thisObject.field(highestResolution)))
        }
        RememberVideoQuality.storeQuality.implement {
            storePickedQuality(store = param(0), resolution = param(1), playback = param(2))
            returnVoid()
        }
        qualityChangedValue.before { RememberVideoQuality.userChangedQuality(capture("quality")) }
        qualityItemClick.before { RememberVideoQuality.userChangedShortsQuality(param(2)) }
    }
}
