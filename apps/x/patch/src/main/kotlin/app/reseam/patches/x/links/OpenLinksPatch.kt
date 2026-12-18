// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.links

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.links.bindings.Links
import app.reseam.x.settings.LinkSettings
import app.reseam.x.settings.XStrings

val openLinks = patch(XPatchStrings.openLinks) {
    description(XPatchStrings.openLinksDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Links, XStrings.sectionLinks, LinkSettings.canonicalLinks))

    execute {
        urlEntity.methods("urlEntityConstructors") { name("<init>") }.forEach {
            after { Links.record(thisObject.field(tcoUrl), thisObject.field(expandedUrl)) }
        }
        urlOpener.before { param(0).assign(Links.canonical(param(0))) }
    }
}

private val urlOpener = method("urlFinalizer") {
    strings("DCM")
    returns(Type.String)
    paramCount(3)
    param(0, Type.String)
    param(2, Type.Boolean)
}

private val urlEntity = klass("urlEntity") { strings("UrlEntity(displayUrl=") }

// UrlEntity's toString reorders its fields; the link handler reads expandedUrl, then url (t.co).
private val linkHandler = method("linkHandler") { strings("MediaEntity should have been removed") }
private val expandedUrlRead = linkHandler.point { field { owner(urlEntity.descriptor) } }
private val expandedUrl = expandedUrlRead.field("expandedUrl")
private val tcoUrl = expandedUrlRead.next { field { owner(urlEntity.descriptor) } }.field("tcoUrl")
