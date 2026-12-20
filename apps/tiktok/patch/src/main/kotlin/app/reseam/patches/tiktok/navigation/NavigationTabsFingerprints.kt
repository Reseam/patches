// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

internal const val AWEME_PACKAGE = "com.ss.android.ugc.aweme"
private const val MAIN_FRAGMENT = "com.bytedance.tiktok.homepage.mainfragment"

internal const val BOTTOM_TAB_PROTOCOL = "$MAIN_FRAGMENT.BottomTabProtocol"
private const val TOP_TAB_PROTOCOL = "$MAIN_FRAGMENT.TopTabProtocol"

// Builds the top bar's tab nodes, returning them paired with the tabs they were built from. Every
// source of top tabs, such as the list preloaded at startup, goes through it.
internal val topTabNodes =
    method("topTabNodes") {
        returns("kotlin.Pair")
        calls(klass("$AWEME_PACKAGE.hometab.base.TopTabNode").method("<init>"))
    }

private val bottomTabsBuilder = method("bottomTabsBuilder") { strings("collectBottomTabsV2: ") }

// Resolves the navigation bar's layout: its tab keys paired with their tabs, one per slot in order.
internal val bottomTabLayout =
    method("bottomTabLayout") {
        returns("kotlin.Pair")
        calledBy(bottomTabsBuilder)
    }

// Resolves the top bar's layout, as bottomTabLayout does for the navigation bar.
internal val topTabLayout =
    method("topTabLayout") {
        returns("kotlin.Pair")
        strings("TopTabOperator")
        calledBy(topTabNodes)
    }

// Finds a navigation bar tab by its key, such as "friends".
internal val bottomTabByKey =
    method("bottomTabByKey") {
        returns(BOTTOM_TAB_PROTOCOL)
        params(Type.String)
        calledBy(bottomTabsBuilder)
    }

// Finds a top bar tab by its key, such as "following".
internal val topTabByKey =
    method("topTabByKey") {
        returns(TOP_TAB_PROTOCOL)
        params(Type.String)
        calledBy(topTabLayout)
    }

// Both layouts reach the registry of tabs by key through the tab manager they belong to.
internal val tabRegistryOfManager =
    method("tabRegistryOfManager") {
        returns(bottomTabByKey.owner)
        calledBy(bottomTabLayout)
    }

internal val tabManagerOfLayout =
    method("tabManagerOfLayout") {
        returns(tabRegistryOfManager.owner)
        calledBy(bottomTabLayout)
    }

// The search icon is the only top bar icon limited to the For You and Following feeds.
internal val searchButtonEnabled =
    method("searchButtonEnabled") {
        name("enabled")
        strings("homepage_hot", "homepage_follow")
    }

// A tab with top tabs of its own, such as Home, is a group.
internal val bottomTabViews =
    listOf("BottomTabNode", "BottomTabNodeGroup").map { node ->
        method("bottomTabView$node") {
            inClass(klass("$AWEME_PACKAGE.hometab.base.$node"))
            returns(Type.View)
        }
    }

// Builds the text label under a navigation bar icon.
internal val navigationLabel =
    method("navigationLabel") {
        returns("com.bytedance.tux.input.TuxTextView")
        calls { owner("android.widget.TextView"); name("setLetterSpacing") }
        calls { owner("android.widget.TextView"); name("setEllipsize") }
    }
