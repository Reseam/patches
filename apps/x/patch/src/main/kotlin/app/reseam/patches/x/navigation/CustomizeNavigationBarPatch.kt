// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.navigation

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.drawerIcon
import app.reseam.patches.x.core.drawerItem
import app.reseam.patches.x.core.openDrawerItem
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xIcon
import app.reseam.patches.x.core.xSettings
import app.reseam.x.navigation.bindings.NavigationBar
import app.reseam.x.settings.NavigationSettings
import app.reseam.x.settings.XStrings

private const val LINKED_HASH_MAP = "java.util.LinkedHashMap"

/** A drawer item by its title in the drawer, and the label it gets in the bar. */
private data class Shortcut(val drawerTitle: String, val label: String)

// In the order of the NavigationBar extension's shortcuts.
private val SHORTCUTS = listOf(
    Shortcut("drawer_history_title", "bookmarks_title"),
    Shortcut("drawer_profile_title", "drawer_profile_title"),
    Shortcut("drawer_settings_title", "settings"),
)

val customizeNavigationBar = patch(XPatchStrings.customizeNavigationBar) {
    description(XPatchStrings.customizeNavigationBarDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(XSettingsPages.Navigation, XStrings.sectionNavigation, NavigationSettings.firstTab, NavigationSettings.secondTab, NavigationSettings.thirdTab, NavigationSettings.fourthTab, NavigationSettings.fifthTab),
    )

    execute {
        landingState.before {
            val tabs = paramOfType(LINKED_HASH_MAP)
            val blank = newInstance(tabData.owner, tabData.proto, int(0), bool(false))
            tabs.assign(NavigationBar.arrange(tabs, blank).cast(LINKED_HASH_MAP))
        }

        val items = SHORTCUTS.map { drawerItem(it.drawerTitle) }
        NavigationBar.drawerItem.implement {
            items.forEachIndexed { i, item -> whenEqual(param(0), int(i)) { returnValue(staticField(item)) } }
            returnNull()
        }
        val tabLabel = method("tabLabel") {
            literals(stringId("tab_explore_title"))
            params(tabType.descriptor)
            returns(Type.Int)
        }
        tabLabel.before {
            val shortcut = NavigationBar.shortcut(param(0))
            SHORTCUTS.forEachIndexed { i, (_, label) ->
                whenEqual(shortcut, staticField(items[i])) { returnValue(int(stringId(label).toInt())) }
            }
        }
        val drawerIcon = drawerIcon()
        tabIcons.all.forEach { tabIcon ->
            tabIcon.before {
                val shortcut = NavigationBar.shortcut(param(0))
                whenNotNull(shortcut) { returnValue(call(drawerIcon, shortcut.cast(drawerIcon.parameterTypes[0]))) }
            }
        }
        // Deep links and the drawer select tabs too, so only the bar's own taps open a shortcut.
        val drawerTypes = klass(openDrawerItem.owner).classDef.interfaces
        for (selectTab in selectTabs.all) {
            val drawer = klass(selectTab.owner).methods("drawer") { params(); custom { returnType in drawerTypes } }.single()
            tabTapped.points { calls(selectTab) }.forEach {
                captureArgumentAs("landing", 0).captureArgumentAs("tab", 1).before {
                    val shortcut = NavigationBar.shortcut(capture("tab"))
                    whenNotNull(shortcut) {
                        capture("landing").call(drawer).cast(openDrawerItem.owner)
                            .call(openDrawerItem, shortcut.cast(openDrawerItem.parameterTypes[0]))
                        returnValue(staticField(unitInstance))
                    }
                }
            }
        }
    }
}

private val landingState = klass("landingBadgesState") {
    strings("LandingBadgesState(accountBadgeCounts=")
}.method("<init>") { hasParam(LINKED_HASH_MAP) }

private val tabData = klass("tabData") { strings("TabData(badgeCount=") }
    .method("<init>") { params(Type.Int, Type.Boolean) }

private val tabType = klass("tabType") { enumConstants("HOME", "EXPLORE", "COMMUNITIES", "SPACES") }

/** A tab's icon, selected and not. */
private val tabIcons = methods("tabIcons") {
    params(tabType.descriptor)
    returns(xIcon.descriptor)
}

// Phones and large screens each have a landing component, and both select tabs the same way.
private val selectTabs = methods("selectTabs") {
    strings("Main Tab changed to ")
    params(tabType.descriptor, FUNCTION0)
}

/** The bar's reference to either component's selectTab. */
private val tabTapped = method("tabTapped") {
    selectTabs.all.forEach { calls(it) }
    paramCount(1)
}
