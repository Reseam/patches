// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideRewardsIcon =
    patch(TikTokPatchStrings.hideRewardsIcon) {
        description(TikTokPatchStrings.hideRewardsIconDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionOverlay,
                InterfaceSettings.hideRewardsIcon,
            ),
        )

        execute {
            gate(InterfaceSettings.hideRewardsIcon) {
                pendantAttaches.forEach { attach ->
                    attach.alwaysReturn()
                    log.info(
                        "Rewards icon: ${attach.descriptor} no longer attaches the floating icons to the feed."
                    )
                }
            }
        }
    }
