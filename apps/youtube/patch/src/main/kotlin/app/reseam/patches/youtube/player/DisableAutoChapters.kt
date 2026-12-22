// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.playerui.bindings.AutoChapters
import app.reseam.youtube.settings.PlayerOverlaySettings
import app.reseam.youtube.settings.YouTubeStrings

val disableAutoChapters = patch(YouTubePatchStrings.disableAutoChapters) {
    description(YouTubePatchStrings.disableAutoChaptersDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings)
    settings(youTubeSettings, section(YouTubeSettingsPages.Overlay, YouTubeStrings.sectionPlayerOverlay, PlayerOverlaySettings.disableAutoChapters))

    execute {
        gate(PlayerOverlaySettings.disableAutoChapters) {
            markersModelConstructor.before {
                param(0).assign(parseProtobuf(markers, "video markers", AutoChapters.withoutAutoChapters(protobufBytes(param(0)))))
            }
        }
    }
}

private val markersModel = method("video markers model") { strings("MacroMarkersListEntityModel{") }

private val markersModelConstructor = method("video markers model constructor") {
    inClass(classTarget("video markers model class") {
        bytecode.findClass(markersModel.owner) ?: error("The video markers model class is missing")
    })
    name("<init>")
}

private val markers = classTarget("video markers") {
    bytecode.findClass(markersModelConstructor.parameterTypes[0]) ?: error("The video markers class is missing")
}
