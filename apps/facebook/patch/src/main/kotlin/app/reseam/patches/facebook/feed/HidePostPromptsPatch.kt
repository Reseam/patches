// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.FeedSettings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.graphql.disableQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables

private const val POST_BUMPER = "NTFeedStoryBumperComponent"

val hidePostPrompts = patch(FacebookPatchStrings.hidePostPrompts) {
    description(FacebookPatchStrings.hidePostPromptsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, queryVariables)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionPosts, FeedSettings.hidePostPrompts, FeedSettings.hideAddFriend))

    execute {
        disableQueryVariables(FeedSettings.hideAddFriend, "enable_post_header_add_friend")
        gate(FeedSettings.hidePostPrompts) {
            postPartRender.before { whenInstanceOf(thisObject, postBumperConstructor.owner) { returnNull() } }
        }
    }
}

// The strip with "Are you interested in this post?", Show less and follow suggestions.
private val postBumperConstructor = method("postBumperConstructor") {
    strings(POST_BUMPER)
    name("<init>")
}

// Draws many parts of a post, photos among them, depending on the class it runs on.
private val postPartRender = method("postPartRender") {
    strings(POST_BUMPER)
    custom { name != "<init>" }
}
