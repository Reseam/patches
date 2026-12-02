// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.search

import app.reseam.facebook.search.bindings.SearchTabs
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.SearchSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val searchFilterTabs = patch(FacebookPatchStrings.searchFilterTabs) {
    description(FacebookPatchStrings.searchFilterTabsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Profile, FacebookStrings.sectionSearch, SearchSettings.postsAndVideosTabs))

    execute {
        SearchTabs.labels.implement { returnValue(call(tabLabels, param(0))) }
        SearchTabs.chip.implement { returnValue(newInstance(chipInit.owner, chipInit.proto, param(0), param(1), param(1))) }
        SearchTabs.label.implement { returnValue(param(0).cast(chipInit.owner).field(chipLabel)) }
        chipTap.before { SearchTabs.tapped(param(2)) }
        chipRowDraw.before { param(2).assign(SearchTabs.chips(param(1).fieldOfType(Type.Context), param(2))) }
    }
}

private val chipBuilder = method("searchChipBuilder") { strings("bootstrap_entities", "PEOPLE", "PLACES") }

// A chip holds whether it is selected, its tab id and its label.
private val chipInit = chipBuilder
    .point { invokeDirect { name("<init>"); params(Type.Boolean, Type.String, Type.String) } }
    .callee("searchChipInit")

// Every draw of the chip row goes through it: the first one, resets and the redraw after a tap.
private val chipRowDraw = chipBuilder
    .point { invokeStatic { hasParam(Type.List); paramCount(4); returns(Type.Void) } }
    .callee("searchChipRowDraw")

private val chipTap = method("searchChipTap") {
    inClass(klass(chipRowDraw.owner))
    paramCount(3)
    hasParam(FB_USER_SESSION)
    hasParam(Type.String)
    returns(Type.Void)
}

private val tabLabels = chipTap
    .point { invokeStatic { params(Type.Context); returns("com.google.common.collect.ImmutableMap") } }
    .callee("searchTabLabels")

private val chipLabel = chipRowDraw
    .point { checkCast(chipInit.owner) }
    .next { field { owner(chipInit.owner); type(Type.String) } }
    .field("searchChipLabel")
