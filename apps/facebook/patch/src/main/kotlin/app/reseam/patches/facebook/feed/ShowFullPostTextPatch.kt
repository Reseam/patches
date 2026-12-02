// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.feed.bindings.PostText
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PostSettings
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val showFullPostText = patch(FacebookPatchStrings.showFullPostText) {
    description(FacebookPatchStrings.showFullPostTextDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionPosts, PostSettings.fullPostText, PostSettings.fullComments))

    execute {
        postTextCut.captureAs("cut").after { capture("cut").assign(PostText.postCut(capture("cut"))) }
        commentTextCut.captureAs("cut").after { capture("cut").assign(PostText.commentCut(capture("cut"))) }
    }
}
