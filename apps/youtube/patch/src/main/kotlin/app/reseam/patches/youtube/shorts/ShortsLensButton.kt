// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.shorts

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patch.settings.gate
import app.reseam.youtube.settings.ShortsSettings

internal fun PatchRuntime.hideShortsLensButton() {
    // Older releases have no Lens button on paused Shorts.
    val containerId = resources.id("id", "lens_paused_state_container")?.toLong() ?: return
    gate(ShortsSettings.hideShortsPausedOverlayButtons) {
        method("show Shorts Lens button") {
            literals(containerId)
            params(Type.String)
            returns(Type.Void)
        }.alwaysReturn()
    }
}
