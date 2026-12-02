// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.feed.bindings.PostText
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PostSettings
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val linesBeforeSeeMore = patch(FacebookPatchStrings.linesBeforeSeeMore) {
    description(FacebookPatchStrings.linesBeforeSeeMoreDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionPosts, PostSettings.postLines, PostSettings.commentLines))

    execute {
        postLineLimits.forEach { after { returnValue(PostText.postLines(result)) } }
        commentLineLimit.captureArgumentAs("lines", 0).before { capture("lines").assign(PostText.commentLines(capture("lines"))) }
    }
}
