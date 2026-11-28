// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.home

import app.reseam.patch.ClassTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.forceFlagWhen
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.home.bindings.HomeTabs
import app.reseam.x.settings.XSettings
import app.reseam.x.settings.XStrings

val customizeHomeTabs = patch(XPatchStrings.customizeHomeTabs) {
    description(XPatchStrings.customizeHomeTabsDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionHome, XSettings.hideForYouTab, XSettings.hideFollowingTab, XSettings.hideAddTab))

    execute {
        HomeTabs.isForYou.implement { returnWhetherTabIs(forYouHomeTab) }
        HomeTabs.isFollowing.implement { returnWhetherTabIs(followingHomeTab) }
        // For You and Following are the fixed tabs every page list starts from: the first pages, the
        // start tab lookup and each rebuild with pinned tabs.
        homeTabbed.point { type("[${homeTab.descriptor}") }
            .next { invokeStatic { params("[${Type.Object}") } }
            .captureArgumentAs("tabs", 0)
            .before { capture("tabs").assign(HomeTabs.visible(capture("tabs"))) }
        gate(XSettings.hideAddTab) {
            homeTabsUpdate.point { field { type(topicsUpsellHomeTab.descriptor) } }
                .next { invokeInterface { name("add") } }
                .skip()
        }
        forceFlagWhen(TRAILING_ADD_BUTTON, XSettings.hideAddTab, false)
    }
}

private val homeTab = klass("homeTab") { strings("Tab(homeTabType=") }

private val forYouHomeTab = klass("forYouHomeTab") {
    strings("ForYou")
    extends(initialHomeTab.returnType)
}

private val topicsUpsellHomeTab = klass("topicsUpsellHomeTab") {
    strings("TopicsUpsell")
    extends(initialHomeTab.returnType)
}

// The + after the tabs.
private const val TRAILING_ADD_BUTTON = "Features(showTrailingAddButton="

private val homeFeatures = klass("homeFeatures") { strings(TRAILING_ADD_BUTTON) }.method("<init>")

private val homeTabbed = method("homeTabbed") {
    name("<init>")
    calls(homeFeatures)
}

private val homeTabsUpdate = method("homeTabsUpdate") {
    calls { owner(homeTab.descriptor); name("<init>") }
    accesses { type(topicsUpsellHomeTab.descriptor) }
}

private fun CodeScope.returnWhetherTabIs(tabType: ClassTarget) {
    whenInstanceOf(param(0).cast(homeTab.descriptor).fieldOfType(initialHomeTab.returnType), tabType.descriptor) { returnValue(bool(true)) }
    returnValue(bool(false))
}
