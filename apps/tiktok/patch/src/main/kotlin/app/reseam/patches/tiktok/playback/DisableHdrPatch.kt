// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.playback

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.playback.bindings.Hdr
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

val disableHdr =
    patch(TikTokPatchStrings.disableHdr) {
        description(TikTokPatchStrings.disableHdrDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.disableHdr,
            ),
        )

        execute {
            gate(PlaybackSettings.disableHdr) {
                forceHdrOff.alwaysReturn(true)
                log.info("Disable HDR: ${forceHdrOff.descriptor} forces HDR off while enabled.")

                // TikTok labels some HDR videos as SDR, so the switch above keeps them; the decoder
                // tone-maps those to SDR instead.
                decoderSetups.forEach {
                    before { call(Hdr.requestSdr, paramOfType("android.media.MediaFormat")) }
                    log.info("Disable HDR: $descriptor asks the video decoder for SDR output.")
                }
            }
        }
    }
