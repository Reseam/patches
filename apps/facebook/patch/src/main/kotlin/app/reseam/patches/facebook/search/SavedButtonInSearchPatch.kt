// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.search

import app.reseam.facebook.search.bindings.SavedButton
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.SearchSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val SEARCH_QUERY = "com.facebook.search.api.GraphSearchQuery"

val savedButtonInSearch = patch(FacebookPatchStrings.savedButtonInSearch) {
    description(FacebookPatchStrings.savedButtonInSearchDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Profile, FacebookStrings.sectionSearch, SearchSettings.savedButton))

    execute {
        searchBarConstructors.forEach {
            point { invokeVirtual { owner("android.widget.TextView"); name("addTextChangedListener") } }
                .after { SavedButton.attach(thisObject.cast("android.widget.LinearLayout")) }
        }
    }
}

private val searchQuerySetter = method("searchQuerySetter") {
    params(SEARCH_QUERY, SEARCH_QUERY, Type.String)
    returns(Type.Void)
}

// Each constructor ends by listening to the search text, once the bar's own views exist.
private val searchBarConstructors = methods("searchBarConstructors") {
    inClass(klass(searchQuerySetter.owner))
    name("<init>")
}
