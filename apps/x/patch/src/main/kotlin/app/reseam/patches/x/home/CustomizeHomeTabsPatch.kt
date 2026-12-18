// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.home

import app.reseam.patch.ClassTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.forceFlagWhen
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xSettings
import app.reseam.x.home.bindings.HomeTabs
import app.reseam.x.settings.HomeSettings
import app.reseam.x.settings.XStrings

val customizeHomeTabs = patch(XPatchStrings.customizeHomeTabs) {
    description(XPatchStrings.customizeHomeTabsDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionHome, HomeSettings.hideForYouTab, HomeSettings.hideFollowingTab, HomeSettings.hideAddTab, HomeSettings.hideHomeTabs))

    execute {
        HomeTabs.isForYou.implement { returnWhetherTabIs(forYouHomeTab) }
        HomeTabs.isFollowing.implement { returnWhetherTabIs(followingHomeTab) }
        // For You and Following are the fixed tabs every page list starts from: the first pages, the
        // start tab lookup and each rebuild with pinned tabs.
        homeTabbed.point { type("[${homeTab.descriptor}") }
            .next { invokeStatic { params("[${Type.Object}") } }
            .captureArgumentAs("tabs", 0)
            .before { capture("tabs").assign(HomeTabs.visible(capture("tabs"))) }
        gate(HomeSettings.hideAddTab) {
            homeTabsUpdate.point { field { type(topicsUpsellHomeTab.descriptor) } }
                .next { invokeInterface { name("add") } }
                .skip()
        }
        forceFlagWhen(TRAILING_ADD_BUTTON, HomeSettings.hideAddTab, false)
        // The tab row is drawn in a composable lambda, whose wrapper keeps the composition's groups when it draws nothing.
        val richTabRow = method("richHomeTabRow") {
            literals(stringId("home_timeline_snooze_indicator_a11y"))
            hasParam(COMPOSER)
        }
        val tabRowSlot = method("homeTabRowSlot") {
            calls(richTabRow)
            paramCount(3)
        }
        gate(HomeSettings.hideHomeTabs) {
            tabRowSlot.before { returnValue(staticField(unitInstance)) }
        }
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
    calls(homeFeatures)
    flags(AccessFlags.CONSTRUCTOR)
}

private val homeTabsUpdate = method("homeTabsUpdate") {
    calls { owner(homeTab.descriptor); name("<init>") }
    accesses { type(topicsUpsellHomeTab.descriptor) }
}

private fun CodeScope.returnWhetherTabIs(tabType: ClassTarget) {
    whenInstanceOf(param(0).cast(homeTab.descriptor).fieldOfType(initialHomeTab.returnType), tabType.descriptor) { returnValue(bool(true)) }
    returnValue(bool(false))
}
