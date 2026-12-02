// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.comments

import app.reseam.facebook.settings.CommentSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.graphql.disableQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables

val customizeComments = patch(FacebookPatchStrings.customizeComments) {
    description(FacebookPatchStrings.customizeCommentsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, queryVariables)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Sharing,
            FacebookStrings.sectionComments,
            CommentSettings.hideBadges,
            CommentSettings.hideDownvotes,
            CommentSettings.hideRelatedContent,
            CommentSettings.hideStars,
        ),
    )

    execute {
        disableQueryVariables(CommentSettings.hideBadges, "enable_comment_identity_badge", "enable_identity_badge_v2")
        disableQueryVariables(CommentSettings.hideDownvotes, "should_fetch_comments_downvote_fields")
        disableQueryVariables(
            CommentSettings.hideRelatedContent,
            "show_related_groups_in_permalink",
            "fetch_group_for_consideration",
            "show_related_content_in_permalink",
        )
        disableQueryVariables(CommentSettings.hideStars, "should_show_stars_attachment_button", "should_include_stars_education_card")
    }
}
