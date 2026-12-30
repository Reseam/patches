// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.invoke
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.playerControls
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings

val playerButtonStyle = patch(YouTubePatchStrings.playerButtonStyle) {
    description(YouTubePatchStrings.playerButtonStyleDescription)
    // Earlier releases only have thin buttons.
    compatibleWith(YOUTUBE_PACKAGE("21.23.492", "21.40.166", "21.51.370"))
    dependsOn(youTubeSettings, playerControls)
    settings(youTubeSettings, section(YouTubeSettingsPages.Controls, YouTubeStrings.sectionPlayerButtons, PlayerControlsSettings.playerButtonStyle))
}
