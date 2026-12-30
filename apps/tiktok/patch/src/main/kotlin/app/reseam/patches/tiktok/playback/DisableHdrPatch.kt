// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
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
                // TikTok labels some HDR videos as SDR, which its own switch leaves alone.
                decoderSetups.all
                    .also { check(it.isNotEmpty()) { "No video decoder setups" } }
                    .forEach { it.before { Hdr.requestSdr(param(0)) } }
            }
        }
    }

private val forceHdrOff =
    klass("com.ss.android.ugc.aweme.video.simplayer.PlayerConfigImpl").method("isForceHdrOff") {
        returns(Type.Boolean)
    }

private val playerCodec = klass("com.ss.ttm.player.UnifiedCodec.IMediaCodec")

private val decoderSetup =
    method("decoderSetup") {
        inClass(playerCodec)
        params("android.media.MediaFormat", "android.view.Surface", "android.media.MediaCrypto")
    }

private val decoderSetups =
    methods("decoderSetups") {
        name(decoderSetup.name)
        custom { proto == decoderSetup.proto && playerCodec.descriptor in classDef.interfaces }
    }
