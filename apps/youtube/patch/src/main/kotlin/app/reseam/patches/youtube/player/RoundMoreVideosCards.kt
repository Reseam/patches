// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.playerui.bindings.MoreVideosCards
import app.reseam.youtube.settings.PlayerOverlaySettings
import app.reseam.youtube.settings.YouTubeStrings

val roundMoreVideosCards = patch(YouTubePatchStrings.roundMoreVideosCards) {
    description(YouTubePatchStrings.roundMoreVideosCardsDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Overlay, YouTubeStrings.sectionEndScreen, PlayerOverlaySettings.roundMoreVideosCards))

    execute {
        gate(PlayerOverlaySettings.roundMoreVideosCards) {
            relatedVideosInflation().point("related videos list") { literal(relatedVideosLayout) }
                .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("list", Type.View)
                .after { MoreVideosCards.roundCards(capture("list")) }
        }
    }
}
