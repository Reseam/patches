// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.navigation.bindings.NavigationLabels
import app.reseam.tiktok.navigation.bindings.NavigationSlots
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val GONE = 8
private const val BOTTOM_SLOTS = 5
private const val TOP_SLOTS = 8

private val SLOTS =
    with(InterfaceSettings) {
        listOf(
            navigationBarSlot1,
            navigationBarSlot2,
            navigationBarSlot3,
            navigationBarSlot4,
            navigationBarSlot5,
            topBarSlot1,
            topBarSlot2,
            topBarSlot3,
            topBarSlot4,
            topBarSlot5,
            topBarSlot6,
            topBarSlot7,
            topBarSlot8,
        )
    }

val navigationTabs =
    patch(TikTokPatchStrings.navigationTabs) {
        description(TikTokPatchStrings.navigationTabsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionNavigation,
                *SLOTS.toTypedArray(),
                InterfaceSettings.hideSearchButton,
                InterfaceSettings.hideNavigationLabels,
            ),
        )

        execute {
            // Only the tabs change: TikTok checks the keys of both bars for duplicates.
            bottomTabLayout.after {
                whenNotNull(result) {
                    val tabs =
                        result.callVirtual("kotlin.Pair", "getSecond", "()Ljava/lang/Object;")
                    val original = NavigationSlots.snapshot(tabs)
                    val registry = thisObject.call(tabManagerOfLayout).call(tabRegistryOfManager)

                    repeat(BOTTOM_SLOTS) { slot ->
                        val key = NavigationSlots.bottomTab(int(slot))
                        whenNotNull(key) {
                            val tab = registry.call(bottomTabByKey, key)
                            NavigationSlots.place(tabs, int(slot), tab)
                        }
                    }

                    NavigationSlots.settleBottomSlots(tabs, original)
                }
            }
            log.info(
                "Navigation: ${bottomTabLayout.descriptor} puts the chosen tab in each navigation bar slot."
            )

            topTabLayout.after {
                whenNotNull(result) {
                    val tabs =
                        result.callVirtual("kotlin.Pair", "getSecond", "()Ljava/lang/Object;")
                    val original = NavigationSlots.snapshot(tabs)
                    val registry = thisObject.call(tabManagerOfLayout).call(tabRegistryOfManager)

                    repeat(TOP_SLOTS) { slot ->
                        val key = NavigationSlots.topTab(int(slot))
                        whenNotNull(key) {
                            val tab = registry.call(topTabByKey, key)
                            NavigationSlots.place(tabs, int(slot), tab)
                        }
                    }

                    NavigationSlots.settleTopSlots(tabs, original)
                }
            }
            log.info(
                "Navigation: ${topTabLayout.descriptor} puts the chosen tab in each top bar slot."
            )

            topTabNodes.after {
                whenNotNull(result) {
                    NavigationSlots.removeEmptiedTopTabs(
                        result.callVirtual("kotlin.Pair", "getFirst", "()Ljava/lang/Object;"),
                        result.callVirtual("kotlin.Pair", "getSecond", "()Ljava/lang/Object;"),
                    )
                }
            }
            log.info("Navigation: ${topTabNodes.descriptor} leaves emptied slots out of the top bar.")

            // Removing a navigation bar tab makes TikTok rebuild both bars from other layouts, so
            // an emptied slot only loses its button.
            bottomTabViews.forEach { bottomTabView ->
                bottomTabView.after {
                    val tab = thisObject.fieldOfType(BOTTOM_TAB_PROTOCOL)
                    whenTrue(NavigationSlots.inEmptiedBottomSlot(tab)) { hide(result) }
                }
                log.info(
                    "Navigation: ${bottomTabView.descriptor} hides the button of an emptied slot."
                )
            }

            gate(InterfaceSettings.hideSearchButton) {
                searchButtonEnabled.alwaysReturn(false)
                log.info(
                    "Navigation: ${searchButtonEnabled.descriptor} returns false: no search button."
                )
            }

            searchButtonEnabled.after {
                whenTrue(NavigationSlots.showsDiscover()) { returnValue(bool(false)) }
            }
            log.info(
                "Navigation: ${searchButtonEnabled.descriptor} drops the search button while Discover is in the navigation bar."
            )

            gate(InterfaceSettings.hideNavigationLabels) {
                navigationLabel.after { NavigationLabels.hide(result) }
                log.info("Navigation: ${navigationLabel.descriptor} hides its label and centers the icons.")
            }
        }
    }

private fun CodeScope.hide(view: ValueRef) =
    view.callVirtual("android.view.View", "setVisibility", "(I)V", int(GONE))
