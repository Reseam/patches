// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.navigation.bindings.NavigationLabels
import app.reseam.tiktok.navigation.bindings.TopTabs
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val GONE = 8

// Removing a bottom tab makes TikTok rebuild both bars from other layouts, so those only lose their
// button.
private val BOTTOM_TABS: Map<ToggleSetting, List<String>> =
    mapOf(
        InterfaceSettings.hideShopTab to listOf("ecommerce.mall.ShopBottomTabProtocol"),
        InterfaceSettings.hideFriendsTab to
            listOf("tab.FriendsTabProtocol", "friendstab.ui.tab.protocol.FriendsTabV3Protocol"),
        InterfaceSettings.hideCreateButton to
            listOf("homepage.ui.view.tab.bottom.publishtab.PublishTabProtocol"),
    )

private val TOP_TABS =
    listOf(
        InterfaceSettings.hideForYouTab,
        InterfaceSettings.hideFollowingTab,
        InterfaceSettings.hideCommunityTab,
        InterfaceSettings.hideLocalTab,
        InterfaceSettings.hideLiveTab,
        InterfaceSettings.hideStemTab,
    )

val navigationTabs =
    patch(TikTokPatchStrings.navigationTabs) {
        description(TikTokPatchStrings.navigationTabsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionNavigation,
                *buildSet {
                    addAll(BOTTOM_TABS.keys)
                    addAll(TOP_TABS)
                    add(InterfaceSettings.hideSearchButton)
                    add(InterfaceSettings.hideNavigationLabels)
                }
                    .toTypedArray(),
            ),
        )

        execute {
            topTabNodes.after {
                whenNotNull(result) {
                    TopTabs.removeHiddenTabs(
                        result.callVirtual("kotlin.Pair", "getFirst", "()Ljava/lang/Object;"),
                        result.callVirtual("kotlin.Pair", "getSecond", "()Ljava/lang/Object;"),
                    )
                }
            }
            log.info("Navigation: ${topTabNodes.descriptor} leaves hidden tabs out of the top bar.")

            BOTTOM_TABS.forEach { (toggle, knownTabs) ->
                // Releases drop tab classes, such as the Friends tab's V3 protocol; checking a
                // missing class would fail at runtime.
                val tabs = knownTabs.filter { bytecode.findClass("$AWEME_PACKAGE.$it") != null }
                check(tabs.isNotEmpty()) { "No tab class for ${toggle.key}" }

                gate(toggle) {
                    bottomTabViews.forEach { bottomTabView ->
                        bottomTabView.after {
                            val tab = thisObject.fieldOfType(BOTTOM_TAB_PROTOCOL)
                            tabs.forEach {
                                whenInstanceOf(tab, "$AWEME_PACKAGE.$it") { hide(result) }
                            }
                        }
                        log.info(
                            "Navigation: ${bottomTabView.descriptor} hides its tab button while ${toggle.key} is on."
                        )
                    }
                }
            }

            gate(InterfaceSettings.hideSearchButton) {
                searchButtonEnabled.alwaysReturn(false)
                log.info(
                    "Navigation: ${searchButtonEnabled.descriptor} returns false: no search button."
                )
            }

            gate(InterfaceSettings.hideNavigationLabels) {
                navigationLabel.after { NavigationLabels.hide(result) }
                log.info("Navigation: ${navigationLabel.descriptor} hides its label and centers the icons.")
            }
        }
    }

private fun CodeScope.hide(view: ValueRef) =
    view.callVirtual("android.view.View", "setVisibility", "(I)V", int(GONE))
