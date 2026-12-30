// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.video

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings

val disableVolumeNormalization = patch(YouTubePatchStrings.disableVolumeNormalization) {
    description(YouTubePatchStrings.disableVolumeNormalizationDescription)
    compatibleWith(YOUTUBE)
    settings(
        youTubeSettings,
        section(
            YouTubeSettingsPages.Video,
            YouTubeStrings.sectionAudio,
            VideoSettings.disableStableVolume,
            VideoSettings.playLoudVideosAtFullVolume,
        ),
    )

    execute {
        gate(VideoSettings.disableStableVolume) {
            stableVolumeSetter.before { param(0).assign(bool(false)) }
        }
        gate(VideoSettings.playLoudVideosAtFullVolume) {
            loudnessGains.points("capped loudness gain") {
                invokeStatic { owner("java.lang.Math"); name("min"); params(Type.Float, Type.Float) }
                argument(0) { literal(1f.toRawBits().toLong()) }
            }.forEach {
                next { resultOf(Type.Float) }.captureAs("gain", Type.Float).after { capture("gain").assign(float(1f)) }
            }
        }
    }
}

// The player logs the dynamic range compression it is handed as "drc.<0|1>".
private val stableVolumeSetter = method("stable volume setter") {
    strings("drc.")
    params(Type.Boolean)
    returns(Type.Void)
}

// Turn a loudness in decibels into a volume factor, 10^(dB/20) capped at 1, so it only ever turns a video down.
// An uncapped factor, which 21.51 has too, makes quiet videos louder and is left alone.
private val loudnessGains = methods("loudness gains") {
    literals(20f.toRawBits().toLong())
    calls { owner("java.lang.Math"); name("pow") }
    calls { owner("java.lang.Math"); name("min"); params(Type.Float, Type.Float) }
}
