// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.links

import app.reseam.messenger.media.bindings.VideoLinks
import app.reseam.messenger.settings.LinkSettings
import app.reseam.meta.bindings.ExternalLinks
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.messenger.core.MESSENGER

private val browser = klass("com.facebook.browser.lite.BrowserLiteActivity")

// Every route into the in-app browser ends here. A video link plays over the chat first, then the external browser
// takes the rest. The redirect waits for super, which Android requires.
val browserRoutes = patch {
    compatibleWith(MESSENGER)

    execute {
        appEntry { VideoLinks.initVideoLinks(application) }
        browserCreated.after {
            val intent = thisObject.callVirtual(Type.Activity, "getIntent", proto("android.content.Intent"))
            whenTrue(VideoLinks.play(thisObject, intent)) { returnVoid() }
            whenEnabled(LinkSettings.openLinksExternally) { whenTrue(ExternalLinks.leaveBrowser(thisObject, intent)) { returnVoid() } }
        }
        browserNewIntent.after {
            whenTrue(VideoLinks.play(thisObject, param(0))) { returnVoid() }
            whenEnabled(LinkSettings.openLinksExternally) { whenTrue(ExternalLinks.leaveBrowser(thisObject, param(0))) { returnVoid() } }
        }
        instagramHandoff.before { whenTrue(VideoLinks.playInApp(param(0), param(1))) { returnVoid() } }
    }
}

private val browserCreated = browser.method("onCreate").point { invoke(Opcode.INVOKE_SUPER) { name("onCreate") } }

private val browserNewIntent = browser.method("onNewIntent").point { invoke(Opcode.INVOKE_SUPER) { name("onNewIntent") } }

// With the Instagram app installed, Messenger hands instagram.com links to it instead of its browser.
private val instagramHandoff = method("instagramHandoff") {
    strings("com.oculus.igvr")
    params(Type.Context, "android.net.Uri")
}
