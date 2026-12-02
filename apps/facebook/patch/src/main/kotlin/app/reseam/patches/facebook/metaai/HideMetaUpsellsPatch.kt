// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.metaai

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.UpsellSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.graphql.disableQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables

val hideMetaUpsells = patch(FacebookPatchStrings.hideMetaUpsells) {
    description(FacebookPatchStrings.hideMetaUpsellsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, queryVariables)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Ads,
            FacebookStrings.sectionUpsells,
            UpsellSettings.hideEdits,
            UpsellSettings.hideImagine,
            UpsellSettings.hideVisualSearch,
            UpsellSettings.hideAvatarPrompts,
            UpsellSettings.hideThreadsFollows,
        ),
    )

    execute {
        disableQueryVariables(UpsellSettings.hideEdits, "fetch_edits_app_deep_dive_pill")
        disableQueryVariables(UpsellSettings.hideImagine, "should_fetch_ai_styles_cta", "should_fetch_if_viewer_can_see_imagine_attachment_button")
        disableQueryVariables(
            UpsellSettings.hideVisualSearch,
            "enable_finds_visual_search_cta_plugin",
            "enable_finds_visual_search_deep_dive_pill",
            "enable_visual_search_deep_dive_pill",
            "enable_stars_deepdive_pill",
            "enable_takeover_for_stars_pill",
        )
        disableQueryVariables(UpsellSettings.hideAvatarPrompts, "should_fetch_birthday_avatar_nt_action")
        disableQueryVariables(UpsellSettings.hideThreadsFollows, "should_fetch_eligibility_for_x_app_follows")
    }
}
