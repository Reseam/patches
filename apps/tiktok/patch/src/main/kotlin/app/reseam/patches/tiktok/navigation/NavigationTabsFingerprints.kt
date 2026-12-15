// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

internal const val AWEME_PACKAGE = "com.ss.android.ugc.aweme"
private const val MAIN_FRAGMENT = "com.bytedance.tiktok.homepage.mainfragment"

internal const val BOTTOM_TAB_PROTOCOL = "$MAIN_FRAGMENT.BottomTabProtocol"

// Builds the top bar's tab nodes, returning them paired with the tabs they were built from. Every
// source of top tabs, such as the list preloaded at startup, goes through it.
internal val topTabNodes =
    method("topTabNodes") {
        returns("kotlin.Pair")
        calls(klass("$AWEME_PACKAGE.hometab.base.TopTabNode").method("<init>"))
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
