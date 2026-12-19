// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.FUNCTION2
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings

val alwaysShowVideoTime = patch(XPatchStrings.alwaysShowVideoTime) {
    description(XPatchStrings.alwaysShowVideoTimeDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.alwaysShowVideoTime))

    execute {
        // Without it, videos under five minutes leave out their time.
        disableFeatureSwitches(VideoSettings.alwaysShowVideoTime, "android_media_playback_hide_short_video_countdown_enabled")
        gate(VideoSettings.alwaysShowVideoTime) {
            // The call passes the controls object first.
            val timeFlag = inlineControls.parameterTypes.withIndex().filter { it.value == Type.Boolean }[3].index + 1
            timelineControls.point { calls(inlineControls) }
                .captureArgumentAs("time", timeFlag)
                .before { capture("time").assign(bool(true)) }
            // Both labels fade a few seconds into the video: the time alone, and the time next to the video's source.
            timeLabel.point { invokeStatic { hasParam(COMPOSER); hasParam(FUNCTION2); returns(Type.Void) } }.skip()
            sourceLabelPolicy.before { paramOfType("kotlin.time.Duration").assign(nullObject) }
        }
    }
}

/** The controls over every video that plays in place, and the labels they draw. */
private val videoControls = klass("videoControls") { strings("0:00:00", " / ") }

// Its fourth of five flags asks for the time.
private val inlineControls = method("inlineControls") {
    inClass(videoControls)
    custom { parameterTypes.count { it == Type.Boolean } == 5 }
}

/** The controls of videos in posts. */
private val timelineControls = method("timelineControls") {
    calls(inlineControls)
    hasParam("Ljava/lang/Float;")
}

private val timeLabel = method("timeLabel") {
    inClass(videoControls)
    params(FUNCTION0, FUNCTION0, FUNCTION0, Type.Long, MODIFIER, Type.Boolean, COMPOSER, Type.Int)
}

/** How long the label with the video's source shows. Without a delay it stays. */
private val sourceLabelPolicy = klass("sourceLabelPolicy") { strings("VideoAttributionPolicy(fadeDuration=") }
    .method("<init>") { paramCount(2) }
