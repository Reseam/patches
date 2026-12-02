// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.stories

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.StorySettings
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
import app.reseam.patches.facebook.graphql.disableQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables

val hideStoryRings = patch(FacebookPatchStrings.hideStoryRings) {
    description(FacebookPatchStrings.hideStoryRingsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, queryVariables)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionStories, StorySettings.hideRingsOnPosts, StorySettings.hideRingsOnComments))

    execute {
        disableQueryVariables(StorySettings.hideRingsOnComments, "enable_story_ring")
        gate(StorySettings.hideRingsOnPosts) {
            postRingRender.before { returnValue(thisObject.fieldOfType(componentCopy.returnType)) }
        }
    }
}

// Draws the story ring around the profile picture at the top of a post.
private val postRing = klass("postRing") { strings("actor_story_ring_thickness") }

private val componentCopy = postRing.method("makeShallowCopy")

private val postRingRender = method("postRingRender") {
    inClass(postRing)
    paramCount(1)
    returns(componentCopy.returnType)
}
