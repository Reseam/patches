// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LockScreen")

package app.reseam.youtube.buttons

import android.view.View
import app.reseam.runtime.Export
import app.reseam.youtube.controls.playerControlButton
import app.reseam.youtube.player.LockMode
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings

@Export
@JvmName("initialize")
fun initializeLockScreen(root: View) {
    playerControlButton(
        root,
        "reseam_lock_screen_button",
        description = YouTubeStrings.lockScreenButtonDescription,
        enabled = { PlayerControlsSettings.lockScreenButton.value },
    ) {
        LockMode.lock()
    }
}
