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

private const val SHOWN = 1
private const val VISIBLE = 0

val alwaysShowSeekBar =
    patch(TikTokPatchStrings.alwaysShowSeekBar) {
        description(TikTokPatchStrings.alwaysShowSeekBarDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionOverlay,
                InterfaceSettings.alwaysShowSeekBar,
            ),
        )

        execute {
            gate(InterfaceSettings.alwaysShowSeekBar) {
                feedVideoControl.after {
                    whenNotNull(result) {
                        seekBarVisibilityFlags.forEach { result.set(it, int(SHOWN)) }
                    }
                }
                log.info(
                    "Seek bar: ${feedVideoControl.descriptor} marks every video's seek bar draggable and visible."
                )

                seekBarStyle.alwaysReturn(VISIBLE)
                log.info("Seek bar: ${seekBarStyle.descriptor} keeps the seek bar visible.")
            }
        }
    }
