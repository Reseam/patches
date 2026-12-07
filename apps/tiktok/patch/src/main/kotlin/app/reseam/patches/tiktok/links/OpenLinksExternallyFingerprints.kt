// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.links

import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods

private const val SPARK_THIRD_CONTEXT = "com.bytedance.hybrid.spark.third.router.SparkThirdContext"

private val smartRoute = klass("com.bytedance.router.SmartRoute")

internal val routeOpens = smartRoute.methods("routeOpens") { name("open") }

internal val routeContext = smartRoute.field("mContext")
internal val routeUrl = smartRoute.field("mUrl")
internal val routeData = smartRoute.field("mData")

// Bio links, search landing pages and the in-app browser open third-party pages here. Of the two
// methods reading the page's container id, only this one takes a Context.
internal val thirdPartyPage =
    method("thirdPartyPage") {
        strings("ContainerId")
        params("android.content.Context", SPARK_THIRD_CONTEXT)
    }

internal val thirdPartyPageUrl = klass(SPARK_THIRD_CONTEXT).field("url")
