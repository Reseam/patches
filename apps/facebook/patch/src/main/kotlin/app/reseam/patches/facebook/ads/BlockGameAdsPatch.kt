// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.ads

import app.reseam.facebook.ads.bindings.GameAds
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.GameSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val blockGameAds = patch(FacebookPatchStrings.blockGameAds) {
    description(FacebookPatchStrings.blockGameAdsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Ads, FacebookStrings.sectionGames, GameSettings.blockGameAds, GameSettings.rewardWithoutAd))

    execute {
        GameAds.reject.implement {
            param(0).cast(promiseReject.owner).call(promiseReject, param(1), param(2), param(3))
            returnVoid()
        }
        GameAds.resolve.implement {
            param(0).cast(promiseResolve.owner).call(promiseResolve, param(1), param(2))
            returnVoid()
        }
        gameMessage.before {
            whenTrue(GameAds.intercept(thisObject.fieldOfType(promiseReject.owner), param(0))) { returnVoid() }
        }
    }
}

// The JavaScript bridge of games played inside Facebook.
private val gameMessage = method("gameMessage") { strings("Invalid JSON received via postMessage: ") }

private val promiseReject = method("promiseReject") {
    inClass(klass(promiseResolve.owner))
    params(Type.String, Type.String, Type.String)
    returns(Type.Void)
}

// The missing space is Facebook's.
private val promiseResolve = method("promiseResolve") {
    strings("Internal error while trying to resolve the promise.")
}
