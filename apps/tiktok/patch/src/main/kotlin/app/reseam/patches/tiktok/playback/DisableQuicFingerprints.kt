// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method

private const val MEDIA_LOADER = "com.ss.mediakit.medialoader"

private val loaderConfig = klass("$MEDIA_LOADER.AVMDLDataLoaderConfigure")

internal val quicLoader = loaderConfig.field("mEnableTTQuicHeLoader")

internal val quicLoaderByNetwork = loaderConfig.field("mEnableTTQuicHeLoaderCheckWithNetworkType")

internal val applyLoaderConfig =
    klass("$MEDIA_LOADER.AVMDLDataLoader").method("setConfigureInternal")

// The Frontier long connection's client takes its transport from its builder and hands it to the
// native client within the constructor, wherever the app chose it.
internal val frontierClientConstructor =
    klass("com.ttnet.org.chromium.net.impl.CronetFrontierClient").method("<init>")

private val transportModes = klass("transportModes") { enumConstants("QUIC", "TLS") }

internal val quicTransport = transportModes.enumConstant("QUIC")

internal val tlsTransport = transportModes.enumConstant("TLS")

// The builder is the constructor's only parameter; the client also has a transport field of its
// own, so the owner tells the two apart.
internal val builderTransport =
    frontierClientConstructor.field("builderTransport") {
        owner(frontierClientConstructor.parameterTypes.single())
        type(transportModes.descriptor)
    }

internal val uploaderQuic = klass("com.ss.bduploader.BDUploadUtil").method("xquicAvalilable")
