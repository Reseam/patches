// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.*
import app.reseam.patch.addMethod
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.*
import app.reseam.patches.youtube.internal.*
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.thumbnails.bindings.AlternativeThumbnailsPatch
import app.reseam.youtube.thumbnails.bindings.DeArrowTitlesFilter

val alternativeThumbnails = patch(YouTubePatchStrings.alternativeThumbnails) {
    description(YouTubePatchStrings.alternativeThumbnailsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(navigationBarHook, playerTypeHook, lithoFilter)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionAlternativeThumbnails,
        AppearanceSettings.altThumbnailHome, AppearanceSettings.altThumbnailSubscriptions,
        AppearanceSettings.altThumbnailLibrary, AppearanceSettings.altThumbnailPlayer,
        AppearanceSettings.altThumbnailSearch, AppearanceSettings.altThumbnailDearrowApiUrl,
        AppearanceSettings.altThumbnailDearrowConnectionToast, AppearanceSettings.dearrowTitles,
        AppearanceSettings.altThumbnailStillsFast,
        AppearanceSettings.altThumbnailStillsTime))

    execute {
        registerLithoFilter(DeArrowTitlesFilter)
        imageRequestConstructor.before {
            param(0).assign(AlternativeThumbnailsPatch.overrideImageURL(param(0)))
        }

        // Pin the image callback by its HTTP parser, then use the stable Cronet interface names.
        val response = klass("org.chromium.net.UrlResponseInfo")
        val getUrl = response.method("getUrl") { params(); returns(Type.String) }
        val getStatus = response.method("getHttpStatusCode") { params(); returns(Type.Int) }
        val callbackOwners = imageResponseStarted.all.map { it.owner }.distinct()
        check(callbackOwners.isNotEmpty()) { "No image response callbacks found" }
        callbackOwners.forEach { owner ->
            val callbacks = klass(owner)
            callbacks.method("onSucceeded") {
                params("org.chromium.net.UrlRequest", response.descriptor)
                returns(Type.Void)
            }.before {
                AlternativeThumbnailsPatch.onResponse(param(1).call(getUrl), param(1).call(getStatus))
            }
            callbacks.method("onFailed") {
                params("org.chromium.net.UrlRequest", response.descriptor, "org.chromium.net.CronetException")
                returns(Type.Void)
            }.before { AlternativeThumbnailsPatch.onFailure(param(0)) }
        }

        // A failed request can have no response. Read the original URL through an app-side
        // interface bridge instead of reflection or depending on an obfuscated field name.
        val request = klass("org.chromium.net.impl.CronetUrlRequest")
        val url = request.method("<init>") { flags(AccessFlags.CONSTRUCTOR) }
            .point("Cronet original URL") { opcode(Opcode.IPUT_OBJECT); field { type(Type.String) } }
            .field()
        request.classDef.addInterface("Lapp/reseam/youtube/thumbnails/AlternativeThumbnailsPatch\$ImageRequest;")
        request.addMethod("reseam_imageUrl", "()Ljava/lang/String;") {
            returnValue(thisObject.field(url))
        }
    }
}

private val imageResponseStarted = methods("image response parsers") {
    name("onResponseStarted")
    strings("Content-Length", "Content-Type", "identity", "application/x-protobuf")
    params("org.chromium.net.UrlRequest", "org.chromium.net.UrlResponseInfo")
    returns(Type.Void)
}
