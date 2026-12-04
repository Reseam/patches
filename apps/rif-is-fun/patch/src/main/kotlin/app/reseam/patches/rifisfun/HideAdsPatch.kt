// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.skipWhen
import app.reseam.patches.redditclient.hideAdsFor

private const val NATIVE_AD = "com.andrewshu.android.reddit.things.objects.NativeAdThreadThing"

val hideAds = hideAdsFor(RIF_IS_FUN) {
    // Skipped, the banner and album ad helpers stay unset, which RIF checks before using them.
    loadAdHelpers.alwaysReturn()
    // Feeds get a native ad row whether or not its helper exists.
    nativeAdRow.skipWhen { bool(true) }
}

private val loadAdHelpers = klass("com.andrewshu.android.reddit.MainActivity").method("<clinit>")

private val nativeAdRow = method("parseFeed") {
    calls { owner(NATIVE_AD); name("<init>") }
    params("java.io.InputStream")
    returns(Type.List)
}
    .point { newInstance(NATIVE_AD) }
    .next { invokeInterface { name("add") } }
