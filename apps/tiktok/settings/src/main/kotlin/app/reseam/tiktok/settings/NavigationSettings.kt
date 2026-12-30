// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object NavigationSettings : SettingsGroup(TikTokStrings) {
    val hideHomeSidePanel by toggle(default = false, icon = Vector.lucide("panel-left"))
    val navigationBarSlot1 by bottomTabChoice()
    val navigationBarSlot2 by bottomTabChoice()
    val navigationBarSlot3 by bottomTabChoice()
    val navigationBarSlot4 by bottomTabChoice()
    val navigationBarSlot5 by bottomTabChoice()
    val hideNavigationLabels by toggle(default = false, icon = Vector.lucide("type"))
    val topBarSlot1 by topTabChoice()
    val topBarSlot2 by topTabChoice()
    val topBarSlot3 by topTabChoice()
    val topBarSlot4 by topTabChoice()
    val topBarSlot5 by topTabChoice()
    val topBarSlot6 by topTabChoice()
    val topBarSlot7 by topTabChoice()
    val topBarSlot8 by topTabChoice()
    val hideSearchButton by toggle(default = false, icon = Vector.lucide("search-x"))
    val translucentNavigationBar by toggle(default = false, icon = Vector.lucide("panel-bottom"))
}

private val keepTab = Choice("default", TikTokStrings.slotDefault)
private val emptySlot = Choice("none", TikTokStrings.slotEmpty)

// Each value is the key TikTok gives the tab.
private fun bottomTabChoice() =
    choice(
        default = keepTab.value,
        choices =
            listOf(
                keepTab,
                emptySlot,
                Choice("home", TikTokStrings.tabHome),
                Choice("friends", TikTokStrings.tabFriends),
                Choice("discover", TikTokStrings.tabDiscover),
                Choice("mall", TikTokStrings.tabShop),
                Choice("shoot", TikTokStrings.tabCreate),
                Choice("inbox", TikTokStrings.tabInbox),
                Choice("my_profile", TikTokStrings.tabProfile),
            ),
        icon = Vector.lucide("panel-bottom"),
    )

private fun topTabChoice() =
    choice(
        default = keepTab.value,
        choices =
            listOf(
                keepTab,
                emptySlot,
                Choice("hot", TikTokStrings.tabForYou),
                Choice("following", TikTokStrings.tabFollowing),
                Choice("explore", TikTokStrings.tabCommunity),
                Choice("friends", TikTokStrings.tabFriends),
                Choice("mall", TikTokStrings.tabShop),
                Choice("nearby", TikTokStrings.tabLocal),
                Choice("live", TikTokStrings.tabLive),
                Choice("stem", TikTokStrings.tabStem),
            ),
        icon = Vector.lucide("panel-top"),
    )
