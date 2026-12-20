// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.playback

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.playback.bindings.RefreshRate
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

val keepRefreshRate =
    patch(TikTokPatchStrings.keepRefreshRate) {
        description(TikTokPatchStrings.keepRefreshRateDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.keepRefreshRate,
            ),
        )

        execute {
            listOf(playerRateWrite, startupRateWrite).forEach {
                it.before { capture("rate").assign(call(RefreshRate.preferredRate, capture("rate"))) }
                log.info(
                    "Keep refresh rate: ${it.method.descriptor} asks for the rate RefreshRate.preferredRate allows."
                )
            }
        }
    }
