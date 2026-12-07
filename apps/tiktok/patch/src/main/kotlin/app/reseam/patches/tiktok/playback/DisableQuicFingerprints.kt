// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.classTarget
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

internal val transportMode =
    klass("org.chromium.wschannel.CronetFrontierConnection").method("covertTransportMode")

private val transportModes =
    classTarget("transportModes") { klass(transportMode.returnType).classDef }

internal val quicTransport = transportModes.enumConstant("QUIC")

internal val tlsTransport = transportModes.enumConstant("TLS")

internal val uploaderQuic = klass("com.ss.bduploader.BDUploadUtil").method("xquicAvalilable")
