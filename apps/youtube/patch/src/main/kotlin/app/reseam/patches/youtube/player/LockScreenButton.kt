// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.lockModeHook
import app.reseam.patches.youtube.internal.playerControls
import app.reseam.patches.youtube.internal.registerPlayerControlIcon
import app.reseam.patches.youtube.internal.registerPlayerControlInitializer
import app.reseam.patches.youtube.internal.registerPlayerControlLayout
import app.reseam.youtube.buttons.bindings.LockScreen
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings

val lockScreenButton = patch(YouTubePatchStrings.lockScreenButton) {
    description(YouTubePatchStrings.lockScreenButtonDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, playerControls, lockModeHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Controls, YouTubeStrings.sectionPlayerButtons, PlayerControlsSettings.lockScreenButton))

    execute {
        resources.addId("reseam_lock_screen_button")
        registerPlayerControlIcon("reseam_lock_screen", "/buttons/reseam_lock_screen.xml", "/buttons/bold/reseam_lock_screen.xml")
        registerPlayerControlLayout("/buttons/lock_screen.xml", "/buttons/bold/lock_screen.xml", "reseam_lock_screen_button", position = 8)
        registerPlayerControlInitializer(LockScreen.initialize)
    }
}
