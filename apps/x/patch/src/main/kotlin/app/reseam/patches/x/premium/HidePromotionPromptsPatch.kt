// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.premium

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.settings.AdsSettings
import app.reseam.x.settings.XStrings

val hidePromotionPrompts = patch(XPatchStrings.hidePromotionPrompts) {
    description(XPatchStrings.hidePromotionPromptsDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Ads, XStrings.sectionPremium, AdsSettings.hidePromotionPrompts))

    execute {
        disableFeatureSwitches(
            AdsSettings.hidePromotionPrompts,
            "x_lite_quick_promote_enabled",
            "android_tweet_promote_button_boost_cta_creation_enabled",
            "android_tweet_promote_button_boost_cta_render_enabled",
            "android_tweet_promote_button_booster_status_label_enabled",
            "android_tweet_promote_button_social_context_label_enabled",
        )
    }
}
