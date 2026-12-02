// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.marketplace

import app.reseam.facebook.marketplace.bindings.SellerProfile
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.MarketplaceSettings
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

private val configModule = klass("com.facebook.catalyst.modules.mobileconfignative.MobileConfigNativeModule")

// React Native reads MobileConfig flags by name or by config and param number.
private val BY_NAME = listOf("getBool", "getBoolWithoutLogging")
private val BY_SPEC = listOf(
    "getBoolForStableSpec",
    "getBoolWithoutLoggingForStableSpec",
    "getBoolWithContextualId",
    "getBoolWithoutLoggingWithContextualId",
)

val showSellerProfiles = patch(FacebookPatchStrings.showSellerProfiles) {
    description(FacebookPatchStrings.showSellerProfilesDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Profile, FacebookStrings.sectionMarketplace, MarketplaceSettings.showSellerProfiles))

    execute {
        BY_NAME.forEach { name ->
            method(name) { inClass(configModule); name(name) }.before {
                whenTrue(SellerProfile.forcesFlag(param(0))) { returnTrue() }
            }
        }
        BY_SPEC.forEach { name ->
            method(name) { inClass(configModule); name(name) }.before {
                whenTrue(SellerProfile.forcesSpec(param(0), param(1))) { returnTrue() }
            }
        }
    }
}
