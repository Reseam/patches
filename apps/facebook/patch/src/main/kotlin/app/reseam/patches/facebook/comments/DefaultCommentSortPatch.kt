// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.comments

import app.reseam.facebook.comments.bindings.CommentSort
import app.reseam.facebook.settings.CommentSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val FETCH_FEEDBACK_PARAMS = "com.facebook.api.ufiservices.common.FetchFeedbackParams"

// An order picked in the sheet arrives as a token and is kept.
val defaultCommentSort = patch(FacebookPatchStrings.defaultCommentSort) {
    description(FacebookPatchStrings.defaultCommentSortDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Sharing, FacebookStrings.sectionComments, CommentSettings.defaultSort))

    execute {
        sortToken.captureAs("token").after { capture("token").assign(CommentSort.token(capture("token"))) }
    }
}

// The comment sheet's query sends the order only when the params carry one.
private val sortToken = method("commentQuery") {
    strings("comment_cta_surface")
    hasParam(FETCH_FEEDBACK_PARAMS)
}.point { string("comment_rendering_intent_token") }
    .previous { field { owner(FETCH_FEEDBACK_PARAMS); type(Type.String) } }
