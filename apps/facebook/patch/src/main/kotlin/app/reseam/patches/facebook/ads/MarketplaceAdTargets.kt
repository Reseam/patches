// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.ads

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val VIDEO_AD_COMPONENT = "com.facebook.fbreactcomponents.marketplacevideo.MarketplaceVideoAdComponent"

// React Native's network module: Marketplace runs its GraphQL queries through it.
internal val reactPostBody = method("reactSendRequest") { strings("Unsupported HTTP request method ") }
    .point { string("POST") }
    .next { invokeInterface { owner("com.facebook.react.bridge.ReadableMap"); name("getString") } }
    .captureArgumentAs("request", 0)
    .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
    .captureAs("body")

// The ad's body builds its React Native component; the boolean read before the name is the ad component's own field.
private val videoAdComponent = method("marketplaceVideoAdBody") { strings(VIDEO_AD_COMPONENT) }
    .point { string(VIDEO_AD_COMPONENT) }
    .previous { field { type(Type.Boolean) } }
    .field()

internal val marketplaceVideoAd = method("marketplaceVideoAd") {
    inClass(klass(videoAdComponent.owner))
    name("render")
}
