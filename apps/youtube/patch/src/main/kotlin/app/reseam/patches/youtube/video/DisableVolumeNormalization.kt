// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.video

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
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
            loudnessGain.before { returnValue(float(1f)) }
            responseLoudnessGain.before { returnValue(param(1)) }
        }
    }
}

// The player logs the dynamic range compression it is handed as "drc.<0|1>".
private val stableVolumeSetter = method("stable volume setter") {
    strings("drc.")
    params(Type.Boolean)
    returns(Type.Void)
}

// A loudness in decibels as a volume factor, 10^(dB/20) capped at 1, so it only ever turns a video down.
private val loudnessGain = method("loudness gain") {
    literals(20f.toRawBits().toLong())
    params(Type.Float)
    returns(Type.Float)
    calls { owner("java.lang.Math"); name("pow") }
}

// The same factor taken from a player response and applied to a volume, the second parameter.
private val responseLoudnessGain = method("player response loudness gain") {
    literals(20f.toRawBits().toLong())
    paramCount(2)
    param(1, Type.Float)
    returns(Type.Float)
    calls { owner("java.lang.Math"); name("pow") }
}
