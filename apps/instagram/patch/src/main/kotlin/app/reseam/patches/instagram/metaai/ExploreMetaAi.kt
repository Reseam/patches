// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.metaai

import app.reseam.instagram.settings.MetaAiSettings
import app.reseam.patch.Type
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patches.instagram.core.USER_SESSION

internal fun hideMetaAiInExplore() = gate(MetaAiSettings.hideInExploreSearch) {
    searchState.after { thisObject.set(metaAiEnabled, bool(false)) }
    metaAiSearchGate.alwaysReturn(false)
}

private val metaAiEnabled = method("exploreSearchBind") {
    inClass(klass("com.instagram.discovery.actionbar.ExploreActionBar"))
    strings("ExploreActionBar.maybeSetupMetaAIForSearch")
}.point { string("ExploreActionBar.maybeSetupMetaAIForSearch") }
    .previous { field { type(Type.Boolean) } }
    .field("exploreMetaAiEnabled")

private val searchState get() = klass(metaAiEnabled.owner).method("<init>") { hasParam(Type.List) }

private val exploreCreated = method("exploreCreated") {
    strings("ExploreFragment.setupGrid")
    name("onCreate")
}

private val searchSetup = method("exploreSearchSetup") {
    calls(searchState)
    name("<init>")
    hasParam(USER_SESSION)
}

private val metaAiSearchGate = method("exploreMetaAiSearch") {
    calledBy(searchSetup)
    calledBy(exploreCreated)
    params(USER_SESSION)
    returns(Type.Boolean)
}
