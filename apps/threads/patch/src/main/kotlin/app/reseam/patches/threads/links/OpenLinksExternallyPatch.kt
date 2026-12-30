// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.threads.links

import app.reseam.meta.bindings.ExternalLinks
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.threads.ThreadsPatchStrings
import app.reseam.patches.threads.core.THREADS
import app.reseam.patches.threads.core.signatureCheck
import app.reseam.patches.threads.core.threadsSettings
import app.reseam.threads.settings.LinkSettings
import app.reseam.threads.settings.ThreadsStrings

val openLinksExternally = patch(ThreadsPatchStrings.openLinksExternally) {
    description(ThreadsPatchStrings.openLinksExternallyDescription)
    compatibleWith(THREADS)
    dependsOn(signatureCheck)
    settings(threadsSettings, section(ThreadsStrings.sectionLinks, LinkSettings.openLinksExternally))

    execute {
        appEntry { listOf("threads.com", "threads.net").forEach { ExternalLinks.keepInApp(string(it)) } }
        gate(LinkSettings.openLinksExternally) {
            browserLaunch.before {
                val context = thisObject.field(klass(browserLaunch.owner).fieldOfType(Type.Context))
                whenTrue(ExternalLinks.openUrl(context, thisObject.field(launchedUrl))) { returnVoid() }
            }
        }
    }
}

// Every link in a post, profile or chat opens here.
private val browserLaunch = method("browserLaunch") {
    strings("ThreadsBrowserLauncher: cookie injection failed; system WebView unavailable")
    params()
}

// Read first, to look at the link's host.
private val launchedUrl = browserLaunch.point { field { owner(browserLaunch.owner); type(Type.String) } }.field("launchedUrl")
