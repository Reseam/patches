// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.PointTarget
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.tiktok.core.AWEME_PACKAGE

private const val MALL = "$AWEME_PACKAGE.ecommerce.mall"

private val shopLinkOpened =
    klass("$MALL.mixhome.mallentry.route.EcMallRouteInterceptor").method("onInterceptRoute")

internal val linkSeesBottomShop = shopSeenByLink("shouldShowMallTab")

internal val linkSeesTopShop = shopSeenByLink("shouldShowMallTopTab")

private fun shopSeenByLink(check: String): PointTarget {
    val hasShop =
        method(check) {
            calledBy(klass("$MALL.ECommerceMallService").method(check))
            params()
            returns(Type.Boolean)
        }
    return shopLinkOpened.point { calls(hasShop) }.next { resultOf() }.captureAs("hasShop")
}
