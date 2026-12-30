// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.proto
import app.reseam.patches.tiktok.core.AWEME_PACKAGE

internal const val MAIN_FRAGMENT = "com.bytedance.tiktok.homepage.mainfragment"
private const val PAIR = "kotlin.Pair"

internal fun ValueRef.nodes() = callVirtual(PAIR, "getFirst", proto(Type.Object)).cast(Type.List)

internal fun ValueRef.tabs() = callVirtual(PAIR, "getSecond", proto(Type.Object)).cast(Type.List)

internal fun CodeScope.tabRegistry() = thisObject.call(tabManager).call(tabRegistry)

private val bottomTabsBuilder = method("bottomTabsBuilder") { strings("collectBottomTabsV2: ") }

internal val bottomTabLayout =
    method("bottomTabLayout") {
        returns(PAIR)
        calledBy(bottomTabsBuilder)
    }

internal val bottomTabByKey =
    method("bottomTabByKey") {
        returns("$MAIN_FRAGMENT.BottomTabProtocol")
        params(Type.String)
        calledBy(bottomTabsBuilder)
    }

internal val topTabNodes =
    method("topTabNodes") {
        returns(PAIR)
        calls(klass("$AWEME_PACKAGE.hometab.base.TopTabNode").method("<init>"))
    }

internal val topTabLayout =
    method("topTabLayout") {
        returns(PAIR)
        strings("TopTabOperator")
        calledBy(topTabNodes)
    }

internal val topTabByKey =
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
internal val BOTTOM_TAB_NODES = listOf("BottomTabNode", "BottomTabNodeGroup")

internal fun bottomTabView(node: String) =
    method("bottomTabView$node") {
        inClass(klass("$AWEME_PACKAGE.hometab.base.$node"))
        paramCount(1)
        returns("android.view.View")
    }
