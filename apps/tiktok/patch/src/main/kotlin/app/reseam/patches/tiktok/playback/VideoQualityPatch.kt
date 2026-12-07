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
import app.reseam.tiktok.playback.bindings.Quality
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

val videoQuality =
    patch(TikTokPatchStrings.videoQuality) {
        description(TikTokPatchStrings.videoQualityDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.maximumQuality,
            ),
        )

        execute {
            listOf(simVideoBitRates, simVideoUrlBitRates).forEach {
                it.before { param(0).assign(call(Quality.filter, param(0))) }
                log.info(
                    "Video quality: ${it.descriptor} keeps only bit rates up to the maximum quality."
                )
            }
        }
    }
