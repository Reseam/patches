// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.AWEME_PACKAGE
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.hide
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.navigation.bindings.NavigationLabels
import app.reseam.tiktok.navigation.bindings.NavigationSlots
import app.reseam.tiktok.settings.NavigationSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val MAIN_FRAGMENT = "com.bytedance.tiktok.homepage.mainfragment"
private const val PAIR = "kotlin.Pair"

val navigationTabs =
    patch(TikTokPatchStrings.navigationTabs) {
        description(TikTokPatchStrings.navigationTabsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Navigation,
                TikTokStrings.sectionNavigation,
                NavigationSettings.navigationBarSlot1,
                NavigationSettings.navigationBarSlot2,
                NavigationSettings.navigationBarSlot3,
                NavigationSettings.navigationBarSlot4,
                NavigationSettings.navigationBarSlot5,
                NavigationSettings.hideNavigationLabels,
            ),
            section(
                TikTokSettingsPages.Navigation,
                TikTokStrings.sectionTopBar,
                NavigationSettings.topBarSlot1,
                NavigationSettings.topBarSlot2,
                NavigationSettings.topBarSlot3,
                NavigationSettings.topBarSlot4,
                NavigationSettings.topBarSlot5,
                NavigationSettings.topBarSlot6,
                NavigationSettings.topBarSlot7,
                NavigationSettings.topBarSlot8,
                NavigationSettings.hideSearchButton,
            ),
        )

        execute {
            NavigationSlots.bottomTab.implement {
                returnValue(param(0).cast(bottomTabByKey.owner).call(bottomTabByKey, param(1)))
            }
            NavigationSlots.topTab.implement {
                returnValue(param(0).cast(topTabByKey.owner).call(topTabByKey, param(1)))
            }
            // TikTok looks for duplicates among the layout's keys, so only its tabs change.
            bottomTabLayout.after {
                NavigationSlots.arrangeBottomTabs(result.tabs(), tabRegistry())
            }
            topTabLayout.after { NavigationSlots.arrangeTopTabs(result.tabs(), tabRegistry()) }
            topTabNodes.after {
                whenNotNull(result) {
                    NavigationSlots.removeEmptiedTopTabs(result.nodes(), result.tabs())
                }
            }
            // Removing a bottom tab makes TikTok rebuild both bars from other layouts, so an
            // emptied slot only loses its button.
            BOTTOM_TAB_NODES.forEach { node ->
                bottomTabView(node).after {
                    val tab = thisObject.fieldOfType("$MAIN_FRAGMENT.BottomTabProtocol")
                    whenTrue(NavigationSlots.isBottomTabEmptied(tab)) { hide(result) }
                }
            }
            searchButtonEnabled.after {
                whenTrue(NavigationSlots.hidesSearchButton()) { returnValue(bool(false)) }
            }
            gate(NavigationSettings.hideNavigationLabels) {
                navigationLabel.after { NavigationLabels.hide(result) }
            }
        }
    }

private fun ValueRef.nodes() = callVirtual(PAIR, "getFirst", proto(Type.Object)).cast(Type.List)

private fun ValueRef.tabs() = callVirtual(PAIR, "getSecond", proto(Type.Object)).cast(Type.List)

private fun CodeScope.tabRegistry() = thisObject.call(tabManager).call(tabRegistry)

private val bottomTabsBuilder = method("bottomTabsBuilder") { strings("collectBottomTabsV2: ") }

private val bottomTabLayout =
    method("bottomTabLayout") {
        returns(PAIR)
        calledBy(bottomTabsBuilder)
    }

private val bottomTabByKey =
    method("bottomTabByKey") {
        returns("$MAIN_FRAGMENT.BottomTabProtocol")
        params(Type.String)
        calledBy(bottomTabsBuilder)
    }

private val topTabNodes =
    method("topTabNodes") {
        returns(PAIR)
        calls(klass("$AWEME_PACKAGE.hometab.base.TopTabNode").method("<init>"))
    }

private val topTabLayout =
    method("topTabLayout") {
        returns(PAIR)
        strings("TopTabOperator")
        calledBy(topTabNodes)
    }

private val topTabByKey =
    method("topTabByKey") {
        returns("$MAIN_FRAGMENT.TopTabProtocol")
        params(Type.String)
        calledBy(topTabLayout)
    }

private val tabRegistry =
    method("tabRegistry") {
        returns(bottomTabByKey.owner)
        calledBy(bottomTabLayout)
    }

private val tabManager =
    method("tabManager") {
        returns(tabRegistry.owner)
        calledBy(bottomTabLayout)
    }

// A tab with top tabs of its own, such as Home, is a group.
private val BOTTOM_TAB_NODES = listOf("BottomTabNode", "BottomTabNodeGroup")

private fun bottomTabView(node: String) =
    method("bottomTabView$node") {
        inClass(klass("$AWEME_PACKAGE.hometab.base.$node"))
        paramCount(1)
        returns("android.view.View")
    }

private val searchButtonEnabled =
    method("searchButtonEnabled") {
        name("enabled")
        strings("homepage_hot", "homepage_follow")
    }

private val navigationLabel =
    method("navigationLabel") {
        returns("com.bytedance.tux.input.TuxTextView")
        calls {
            owner("android.widget.TextView")
            name("setLetterSpacing")
        }
        calls {
            owner("android.widget.TextView")
            name("setEllipsize")
        }
    }
