// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.links

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.LinkSettings
import app.reseam.meta.bindings.ExternalLinks
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val INTENT = "android.content.Intent"
private val BROWSERS = listOf(
    "com.facebook.browser.litev2.lite.BrowserLiteDIActivity",
    "com.facebook.browser.lite.BrowserLiteActivity",
)

val openLinksExternally = patch(FacebookPatchStrings.openLinksExternally) {
    description(FacebookPatchStrings.openLinksExternallyDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Sharing, FacebookStrings.sectionLinks, LinkSettings.openLinksExternally))

    execute {
        gate(LinkSettings.openLinksExternally) {
            browserLauncher.before {
                whenTrue(ExternalLinks.open(param(0), paramOfType(INTENT))) { returnVoid() }
            }
            // Some surfaces start the browsers directly. The redirect waits for super, which Android requires.
            BROWSERS.forEach { browser ->
                superCall(klass(browser).method("onCreate")).after {
                    whenTrue(ExternalLinks.leaveBrowser(thisObject, thisObject.callVirtual(Type.Activity, "getIntent", proto(INTENT)))) {
                        returnVoid()
                    }
                }
                superCall(klass(browser).method("onNewIntent")).after {
                    whenTrue(ExternalLinks.leaveBrowser(thisObject, param(0))) { returnVoid() }
                }
            }
        }
    }
}

private fun superCall(lifecycle: MethodTarget) = lifecycle.point { invoke(Opcode.INVOKE_SUPER) { name(lifecycle.name) } }

// Where every other route decides to open the in-app browser.
private val browserLauncher = method("browserLauncher") {
    strings("handleByBrowserLite")
    params(Type.Context, INTENT, FB_USER_SESSION)
}
