// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods

internal val forceHdrOff =
    klass("com.ss.android.ugc.aweme.video.simplayer.PlayerConfigImpl").method("isForceHdrOff")

private val playerCodec = klass("com.ss.ttm.player.UnifiedCodec.IMediaCodec")

// The step of the player's codec interface that hands the format to an Android decoder.
private val decoderSetup =
    method("decoderSetup") {
        inClass(playerCodec)
        params("android.media.MediaFormat", "android.view.Surface", "android.media.MediaCrypto")
    }

// The step in each codec the player can use.
internal val decoderSetups =
    methods("decoderSetups") {
        name(decoderSetup.name)
        params("android.media.MediaFormat", "android.view.Surface", "android.media.MediaCrypto")
        custom { playerCodec.descriptor in classDef.interfaces }
    }
