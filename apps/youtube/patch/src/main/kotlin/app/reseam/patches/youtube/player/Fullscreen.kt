// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.mainActivityOnCreate
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.mainActivityHook
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.youtube.playerui.bindings.Fullscreen
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

val fullscreen = patch(YouTubePatchStrings.fullscreen) {
    description(YouTubePatchStrings.fullscreenDescription)
    compatibleWith(YOUTUBE)
    dependsOn(mainActivityHook, playerTypeHook, disableFullscreenGestures)
    settings(
        youTubeSettings,
        section(
            YouTubeSettingsPages.Player,
            YouTubeStrings.sectionFullscreen,
            PlayerSettings.fullscreenVideoSize,
            PlayerSettings.fullscreenVideoZoom,
            PlayerSettings.fullscreenVideoPosition,
            PlayerSettings.exitFullscreenAtEnd,
        ),
    )

    execute {
        mainActivityOnCreate.after { Fullscreen.initialize() }
        videoViewLayout.after { Fullscreen.layoutVideo(thisObject) }
    }
}

// The view that holds the video surface, sized to the video's aspect ratio inside the player.
internal val videoViewLayout = method("video view layout") {
    inClass(klass("video view") { strings("Requested view is not supported.") })
    name("onLayout")
    params(Type.Boolean, Type.Int, Type.Int, Type.Int, Type.Int)
}

