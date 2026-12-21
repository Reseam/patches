// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.premium

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.settings.AdsSettings
import app.reseam.x.settings.XStrings

val hidePremiumUpsells = patch(XPatchStrings.hidePremiumUpsells) {
    description(XPatchStrings.hidePremiumUpsellsDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Ads, XStrings.sectionPremium, AdsSettings.hidePremiumUpsells, AdsSettings.hideAppOpenPaywall))

    execute {
        disableFeatureSwitches(
            AdsSettings.hidePremiumUpsells,
            "subscriptions_upsells_get_verified_drawer_card_enabled",
            "subscriptions_upsells_get_verified_drawer_pill_enabled",
            "subscriptions_upsells_home_nav_follow_button_enabled",
            "subscriptions_upsells_premium_home_nav_offer_enabled",
            "subscriptions_upsells_long_video_upload_composer_enabled",
            "subscriptions_upsells_premium_home_nav_enabled",
            "subscriptions_upsells_get_verified_drawer_card_discount_enabled",
            "subscriptions_upsells_get_verified_profile",
            "subscriptions_upsells_get_verified_profile_card",
            "subscriptions_upsells_get_verified_profile_rotation_enabled",
            "subscriptions_upsells_get_verified_profile_discount_own_enabled",
            "subscriptions_upsells_get_verified_profile_discount_visitor_enabled",
            "subscriptions_upsells_verified_profile_visitor_upsell_enabled",
            "subscriptions_upsells_verified_profile_visitor_upsell_redesign_enabled",
            "subscriptions_upsell_visitor_verified_profile",
            "subscriptions_upsells_4k_video_upload_composer_enabled",
            "subscriptions_upsells_articles_post_composer_promo_variant_enabled",
            // Subscribers with the feature skip these reads; only the upsell path consults them.
            "subscriptions_upsells_highlights_enabled",
            "subscriptions_upsells_bookmark_folders_enabled",
            "x_lite_dismiss_ad_premium_upsell_enabled",
            "x_lite_quick_promote_premium_paywall_enabled",
        )
        disableFeatureSwitches(AdsSettings.hideAppOpenPaywall, "premium_paywall_on_app_load_journey_enabled")
        // Both return a model or null; the UI already handles null as "nothing to show".
        gate(AdsSettings.hidePremiumUpsells) {
            homeNavUpgrade.alwaysReturnNull()
            premiumOffer.alwaysReturnNull()
            // The menu wraps the entry in listOfNotNull, so a null leaves it out.
            postMenu.point { field { owner(editUpsell.owner); name(editUpsell.name) } }
                .captureAs("editUpsell")
                .after { capture("editUpsell").assign(nullObject) }
            // The composer shows a video upload upsell only when it has picked one.
            videoUploadUpsell.point { string(FULL_HD_BYPASS) }
                .next { opcode(Opcode.SGET_OBJECT) }
                .captureAs("fullHdUpsell")
                .after { capture("fullHdUpsell").assign(nullObject) }
        }
    }
}

// Builds the top-right Upgrade button model, with or without the current discount.
val homeNavUpgrade = method("homeNavUpgrade") {
    strings("subscriptions_upsells_premium_home_nav_offer_enabled")
    returns(Type.Object)
}

// Fetches the ComPlat offer behind the "N% off" pills in the drawer and the composer.
private val premiumOfferLoad = method("premiumOfferLoad") { strings("Failed to load ComPlat upsell offer: ") }

// Returns the offer, fetching it once; null when there is none.
private val premiumOffer = method("premiumOffer") {
    calls(premiumOfferLoad)
    params("Lkotlin/coroutines/Continuation;")
    returns(Type.Object)
}

// Without this switch, picks the full HD upsell for a video the account can't upload in full HD. Forcing the switch
// instead would also change what the encoder makes.
private const val FULL_HD_BYPASS = "media_upload_1080p_video_subscription_bypass_enabled"
private val videoUploadUpsell = method("videoUploadUpsell") { strings(FULL_HD_BYPASS, "full_hd_video_upload_upsell_last_shown_at") }

private val postMenuOption = klass("postMenuOption") { enumConstants("Edit", "EditWithTwitterBlue") }
private val editUpsell = postMenuOption.enumConstant("EditWithTwitterBlue")

// Builds a post's menu, with the Premium edit entry when editing is locked.
val postMenu = method("postMenu") {
    strings("subscriptions_feature_labs_1004")
    accesses { owner(editUpsell.owner); name(editUpsell.name) }
}
