// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.hide

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.youtube.core.bindings.Views
import app.reseam.youtube.settings.CommentsSettings

// The card itself is shown again with the player controls, its content is not.
internal fun PatchRuntime.hideFullscreenComments() {
    // Older releases have no comments card in fullscreen.
    val contentId = resources.id("id", "comments_teaser_element_container")?.toLong() ?: return
    gate(CommentsSettings.hideCommentsInFullscreen) {
        method("fullscreen comments card") { literals(contentId) }
            .point("fullscreen comments content") {
                invokeVirtual { name("setId"); params(Type.Int) }
                argument(1) { literal(contentId) }
            }
            .captureArgumentAs("content", 0, Type.View)
            .after { Views.hide(capture("content")) }
    }
}
