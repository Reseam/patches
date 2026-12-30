// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.playerui.bindings.DualCaptions
import app.reseam.youtube.settings.PlayerOverlaySettings
import app.reseam.youtube.settings.YouTubeStrings

val dualCaptions = patch(YouTubePatchStrings.dualCaptions) {
    description(YouTubePatchStrings.dualCaptionsDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Overlay, YouTubeStrings.sectionPlayerOverlay, PlayerOverlaySettings.secondCaptionLanguage))

    execute {
        httpRequest.before { DualCaptions.request(thisObject, param(0).field(requestUrl)) }
        cronetResponse.before { param(1).assign(DualCaptions.response(param(0), param(1))) }
        DualCaptions.download.implement {
            param(0).cast(httpRequest.owner).call(httpRequest, call(getRequest, param(1)).call(buildRequest))
            returnVoid()
        }
    }
}

// YouTube's HTTP client, which caption downloads go through: it sends a request through Cronet and waits for the answer.
internal val httpRequest = method("HTTP client request") {
    paramCount(1)
    calls(klass("org.chromium.net.CronetEngine").method("newUrlRequestBuilder"))
    calls { params("org.chromium.net.UrlRequest\$Builder", "java.util.Collection") }
}

private val requestClass = classTarget("HTTP request") {
    bytecode.findClass(httpRequest.parameterTypes.single()) ?: error("The HTTP request class is missing")
}

internal val requestUrl = requestClass.fieldOfType(Type.String)

// A GET request has method 1; POST has 2.
private val getRequest = method("HTTP GET request") {
    inClass(requestClass)
    flags(AccessFlags.STATIC)
    params(Type.String)
    literals(1L)
}

private val buildRequest = method("HTTP request build") {
    inClass(klass(getRequest.returnType))
    params()
    returns(requestClass.descriptor)
}

// Turns each response Cronet delivers into the client's own, with its body.
internal val cronetResponse = method("Cronet response") {
    params("org.chromium.net.UrlResponseInfo", "java.io.InputStream")
}
