// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.redditclient

import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.XmlDocument
import app.reseam.patch.className
import app.reseam.patch.points
import app.reseam.patch.redirectTo
import app.reseam.redditclient.bindings.BrowserLogin
import app.reseam.redditclient.bindings.BrowserLoginActivity

internal fun PatchRuntime.logInThroughBrowser(loginScreen: MethodTarget, redirectUri: String) {
    val scheme = redirectUri.substringBefore("://")
    // Android opens a web address in the browser, so the app would never hear of it.
    if (scheme == "http" || scheme == "https") return

    loginScreen.points { invokeVirtual { owner("android.webkit.WebView"); name("loadUrl") } }.all.forEach { it.redirectTo(BrowserLogin.open) }
    manifest.edit {
        findByTag("application").first().appendChild(
            createElement("activity").apply {
                this["android:name"] = className(BrowserLoginActivity.descriptor)
                this["android:exported"] = "true"
                this["android:launchMode"] = "singleTask"
                this["android:theme"] = "@android:style/Theme.Translucent.NoTitleBar"
                this["android:configChanges"] = "orientation|screenSize|smallestScreenSize|screenLayout|keyboard|keyboardHidden|uiMode"
                appendChild(links("intent-filter", scheme, "DEFAULT", "BROWSABLE"))
            },
        )
        val queries = findByTag("queries").firstOrNull() ?: createElement("queries").also { root.appendChild(it) }
        queries.appendChild(links("intent", "http", "BROWSABLE"))
    }
}

private fun XmlDocument.links(tag: String, scheme: String, vararg categories: String) = createElement(tag).apply {
    appendChild(createElement("action").apply { this["android:name"] = "android.intent.action.VIEW" })
    for (category in categories) {
        appendChild(createElement("category").apply { this["android:name"] = "android.intent.category.$category" })
    }
    appendChild(createElement("data").apply { this["android:scheme"] = scheme })
}
