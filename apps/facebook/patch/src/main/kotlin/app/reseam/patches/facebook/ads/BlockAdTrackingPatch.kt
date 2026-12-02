// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.ads

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.signatureCheck

val blockAdTracking = patch(FacebookPatchStrings.blockAdTracking) {
    description(FacebookPatchStrings.blockAdTrackingDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)

    execute {
        listOf(adScreenshotReport, advertiserIdReport, installAttributionReport, launchAdIdsReport).forEach { it.alwaysReturn() }
        attributionIdQuery.alwaysReturnNull()
    }
}

private val adScreenshotReport = method("adScreenshotReport") {
    strings("screen_shot")
    params(Type.String)
    returns(Type.Void)
}

private val advertiserIdReport = method("advertiserIdReport") { strings("reportAdid") }

private val installAttributionReport = method("installAttributionReport") {
    strings("META-INF/FBMETA", "advertising_id")
    name("run")
}

private val launchAdIdsReport = method("launchAdIdsReport") { strings("Failed to read gaid for fb4a_launch_custom_data") }

// Other apps' Facebook SDK reads the advertising and attribution ids here.
private val attributionIdQuery = method("attributionIdQuery") {
    inClass(klass("com.facebook.katana.provider.AttributionIdProvider\$Impl"))
    returns("android.database.Cursor")
    paramCount(5)
}
