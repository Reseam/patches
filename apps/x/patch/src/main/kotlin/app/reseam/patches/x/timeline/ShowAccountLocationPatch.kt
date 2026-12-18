// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.dex.stringValue
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.addToPostHeaders
import app.reseam.patches.x.core.androidView
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xApi
import app.reseam.patches.x.core.xPosts
import app.reseam.patches.x.core.xSettings
import app.reseam.x.accountlocation.bindings.LocationLabel
import app.reseam.x.compose.bindings.LocationFactory
import app.reseam.x.compose.bindings.LocationUpdate
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val showAccountLocation = patch(XPatchStrings.showAccountLocation) {
    description(XPatchStrings.showAccountLocationDescription)
    compatibleWith(X)
    dependsOn(xApi, xPosts)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.showAccountLocation))

    execute {
        val queryId = aboutProfileQueryId()
        LocationLabel.aboutProfileQueryId.implement { returnValue(string(queryId)) }
        LocationFactory.invoke.implement { returnValue(LocationLabel.create(param(0).cast(Type.Context))) }
        LocationUpdate.invoke.implement {
            LocationLabel.bind(param(0).cast(Type.View), thisObject.fieldOfType(Type.Object))
            returnValue(staticField(unitInstance))
        }
        appEntry { LocationLabel.init(application) }
        addToPostHeaders { post, composer ->
            androidView(newInstance(LocationFactory.descriptor), newInstance(LocationUpdate.descriptor, "(${Type.Object})V", post), composer)
        }
    }
}

// X's servers store its queries, each under a 22-character id that the query's class returns.
private val STORED_QUERY_ID = Regex("[A-Za-z0-9_-]{22}")

private fun aboutProfileQueryId(): String =
    klass("aboutProfileQuery") { strings("AboutProfileQuery(rest_id=") }.classDef.virtualMethods
        .flatMap { it.instructions }
        .mapNotNull { it.stringValue }
        .single(STORED_QUERY_ID::matches)
