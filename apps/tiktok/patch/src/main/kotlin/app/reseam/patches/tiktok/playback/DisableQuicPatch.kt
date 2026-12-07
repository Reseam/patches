// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.playback

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

val disableQuic =
    patch(TikTokPatchStrings.disableQuic) {
        description(TikTokPatchStrings.disableQuicDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.disableQuic,
            ),
        )

        execute {
            gate(PlaybackSettings.disableQuic) {
                applyLoaderConfig.before {
                    param(0).set(quicLoader, int(0))
                    param(0).set(quicLoaderByNetwork, int(0))
                }
                log.info(
                    "Disable QUIC: ${applyLoaderConfig.descriptor} turns off the media loader's QUIC loaders."
                )

                // The native client is created inside the constructor, so the builder changes
                // before it runs.
                frontierClientConstructor.before {
                    val builder = paramOfType(builderTransport.owner)
                    whenEqual(builder.field(builderTransport), staticField(quicTransport)) {
                        builder.set(builderTransport, staticField(tlsTransport))
                    }
                }
                log.info(
                    "Disable QUIC: ${frontierClientConstructor.descriptor} connects with TLS instead of QUIC."
                )

                uploaderQuic.alwaysReturn(false)
                log.info("Disable QUIC: ${uploaderQuic.descriptor} reports QUIC as unavailable.")
            }
        }
    }
