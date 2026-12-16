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

val hideTakoButton =
    patch(TikTokPatchStrings.hideTakoButton) {
        description(TikTokPatchStrings.hideTakoButtonDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionOverlay,
                InterfaceSettings.hideTakoButton,
            ),
        )

        execute {
            gate(InterfaceSettings.hideTakoButton) {
                takoSlotShown.alwaysReturn(false)
                log.info(
                    "Tako button: ${takoSlotShown.descriptor} never loads the button above the author's picture."
                )

                takoRoofSlotShown.alwaysReturn(false)
                log.info(
                    "Tako button: ${takoRoofSlotShown.descriptor} never loads the button's other placement."
                )

                takoRightBottomEntrance.alwaysReturnNull()
                log.info(
                    "Tako button: ${takoRightBottomEntrance.descriptor} never adds the bottom-right entrance."
                )
            }
        }
    }
