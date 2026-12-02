// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.marketplace

import app.reseam.facebook.marketplace.bindings.ListingGap
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.MarketplaceSettings
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val INSETS = "androidx.core.graphics.Insets"

val fixMarketplaceListingGap = patch(FacebookPatchStrings.fixMarketplaceListingGap) {
    description(FacebookPatchStrings.fixMarketplaceListingGapDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Profile, FacebookStrings.sectionMarketplace, MarketplaceSettings.fixListingGap))

    execute {
        appEntry { ListingGap.init(application) }
        gate(MarketplaceSettings.fixListingGap) {
            safeAreaInsets.before { param(0).assign(ListingGap.trim(param(0))) }
        }
    }
}

// Converts the window's safe-area insets for React Native, at first read and on every change.
private val safeAreaInsets = method("reactSafeAreaInsets") {
    inClass(klass("com.facebook.fbreact.safearea.ReactSafeArea"))
    params(INSETS)
    returns("com.facebook.react.bridge.WritableNativeMap")
}
