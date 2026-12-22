// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.hide

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.settings.gate
import app.reseam.youtube.settings.FeedSettings

// The bar shows the connection too, so it is told the app is not incognito instead of being hidden.
internal fun PatchRuntime.hideIncognitoBar() {
    val incognito = requireNotNull(resources.id("string", "bottom_status_bar_incognito_mode")) {
        "string/bottom_status_bar_incognito_mode is missing"
    }.toLong()
    // One bar for the app and one for voice search. Each gets its state as booleans: the first ends with a
    // message, two after the incognito one, the second takes only whether the phone is online and incognito.
    val appBar = method("app status bar") {
        calls(method("app incognito bar") { literals(incognito); params(Type.Boolean) })
        hasParam(Type.String)
    }
    val voiceSearchBar = method("voice search status bar") {
        calls(method("voice search incognito bar") { literals(incognito); params() })
        params(Type.Boolean, Type.Boolean)
    }
    gate(FeedSettings.hideIncognitoBar) {
        appBar.before { param(appBar.parameterTypes.indexOf(Type.String) - 2).assign(bool(false)) }
        voiceSearchBar.before { param(1).assign(bool(false)) }
    }
}
