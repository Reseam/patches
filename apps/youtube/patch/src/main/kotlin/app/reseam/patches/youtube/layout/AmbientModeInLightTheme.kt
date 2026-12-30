// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

val ambientModeInLightTheme = patch(YouTubePatchStrings.ambientModeInLightTheme) {
    description(YouTubePatchStrings.ambientModeInLightThemeDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionAmbientMode, PlayerSettings.ambientModeInLightTheme))

    execute {
        gate(PlayerSettings.ambientModeInLightTheme) {
            darkThemeCheck.before { capture("isDark").assign(bool(true)) }
        }
    }
}

private val containerState = klass("ambient container state") {
    strings("ACTIVE_VISIBLE", "ACTIVE_INVISIBLE", "INACTIVE")
}

private val showBackgrounds = method("show ambient backgrounds") {
    flags(AccessFlags.STATIC)
    params("java.util.Set", containerState.descriptor)
    returns(Type.Void)
}

// The controller keeps whether the theme is dark and leaves the page's glow off without it.
private val darkThemeCheck = method("ambient visibility controller") {
    inClass(klass(showBackgrounds.owner))
    name("<init>")
}
    .point("dark theme") { opcode(Opcode.SGET_OBJECT) }
    .next { opcode(Opcode.IPUT_BOOLEAN) }
    .captureAs("isDark", Type.Boolean)
