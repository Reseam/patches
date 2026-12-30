// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.lazyFlag
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val PREVIOUS_DESIGN = 0

val previousLikeAnimation =
    patch(TikTokPatchStrings.previousLikeAnimation) {
        description(TikTokPatchStrings.previousLikeAnimationDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionVideoButtons,
                InterfaceSettings.previousLikeAnimation,
            ),
        )

        execute {
            gate(InterfaceSettings.previousLikeAnimation) {
                likeDesign.alwaysReturn(PREVIOUS_DESIGN)
            }
        }
    }

private val likeDesign = lazyFlag("likeDesign", "digg_ui_optimize_exp", Type.Int)
