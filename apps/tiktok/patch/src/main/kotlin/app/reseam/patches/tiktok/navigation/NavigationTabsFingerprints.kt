// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

internal const val AWEME_PACKAGE = "com.ss.android.ugc.aweme"
private const val MAIN_FRAGMENT = "com.bytedance.tiktok.homepage.mainfragment"

internal const val BOTTOM_TAB_PROTOCOL = "$MAIN_FRAGMENT.BottomTabProtocol"
internal const val SHOP_TOP_TAB = "$AWEME_PACKAGE.ecommerce.mall.ShopTopTabProtocol"

internal val shopTopTabEnabled = klass(SHOP_TOP_TAB).method("enable")

private val tabRegistry =
    klass("tabRegistry") { hasInstanceField("Lcom/ss/android/ugc/aweme/spi/HomeTabWrapperService;") }

internal val topTabByKey =
    method("topTabByKey") {
        inClass(tabRegistry)
        returns("$MAIN_FRAGMENT.TopTabProtocol")
    }

// A tab with top tabs of its own, such as Home, is a group.
internal val bottomTabViews =
    listOf("BottomTabNode", "BottomTabNodeGroup").map { node ->
        method("bottomTabView$node") {
            inClass(klass("$AWEME_PACKAGE.hometab.base.$node"))
            returns(Type.View)
        }
    }
