// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.feed.bindings.FeedWords
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.FilterSettings
import app.reseam.patch.appEntry
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FEED_UNIT_EDGE
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.GRAPHQL_STORY
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val filterFeed = patch(FacebookPatchStrings.filterFeed) {
    description(FacebookPatchStrings.filterFeedDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, feedFilter)
    settings(
        facebookSettings,
        section(FacebookSettingsPages.Home, FacebookStrings.sectionFilter, FilterSettings.hiddenWords, FilterSettings.hiddenPeople, FilterSettings.hiddenSites),
    )

    execute {
        appEntry { FeedWords.enable() }
        FeedWords.story.implement {
            val unit = param(0).cast(FEED_UNIT_EDGE).call(edgeUnit)
            whenInstanceOf(unit, GRAPHQL_STORY) { returnValue(unit) }
            returnNull()
        }
        FeedWords.message.implement { returnValue(param(0).cast(GRAPHQL_STORY).call(storyField("message"))) }
        FeedWords.actors.implement { returnValue(param(0).cast(GRAPHQL_STORY).call(storyField("actors"))) }
        FeedWords.attachments.implement { returnValue(param(0).cast(GRAPHQL_STORY).call(storyField("attachments"))) }
    }
}

// A GraphQL model's getter loads its field's key, the hash of the field name.
private fun storyField(name: String) = method("story.$name") {
    inClass(klass(GRAPHQL_STORY))
    params()
    literals(name.hashCode().toLong())
}
